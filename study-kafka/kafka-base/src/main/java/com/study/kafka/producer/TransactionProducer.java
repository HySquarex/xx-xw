package com.study.kafka.producer;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.errors.ProducerFencedException;
import org.apache.kafka.common.serialization.StringSerializer;

import java.util.Properties;
import java.util.concurrent.ExecutionException;

/**
 * kafka 事务特性
 * 1、保证消息的原子性，在一个事务内的消息要么全部成功，要么全部失败，事务可以跨多个主题和分区
 * 2、保证消息的幂等性，如果只开启幂等性的话在生产者重启后由于生产者id的变更会导致kafka对于消息的唯一性判断出现问题，可能导致消息重复，而开启事务可以保证在事务重启后producer id 不变
 * 3、事务的开启也依赖幂等，所以开启事务需要开启幂等
 * 4、消费者端需要配置隔离级别，如果隔离级别是读未提交，那未提交的事务消息 也会被消费
 */
public class TransactionProducer {
    public static void main(String[] args) {
        // 1. 配置
        Properties properties = new Properties();
// bootstrap.servers kafka集群地址 host1:port1,host2:port2 ....
        properties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "127.0.0.1:9092");
// key.deserializer 消息key序列化方式
        properties.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
// value.deserializer 消息体序列化方式
        properties.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());

        // 批量发送消息的大小，默认16kb
        properties.put(ProducerConfig.BATCH_SIZE_CONFIG, 16384);
        // 批量发送消息的等待时间，默认0,来一条发送一条
        properties.put(ProducerConfig.LINGER_MS_CONFIG, 0);


        // 开启幂等性，默认开启，保证消息的精确一次性，开启幂等性需要同时保证 ack=all,retries>0, max.in.flight.requests.per.connection<=5,如果存在冲突会抛出异常
        properties.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG,true);

        // ack 配置 0，1 -1 ，0表示不等待ack，1表示leader ack，-1表示isr ack, -1和all等价，表示isr副本都ack才算消息发送成功，保证消息不丢失，但吞吐量较低
        properties.put(ProducerConfig.ACKS_CONFIG, "all");
        // 重试次数
        properties.put(ProducerConfig.RETRIES_CONFIG, 3);
        // 重试间隔时间，默认100ms
        properties.put(ProducerConfig.RETRY_BACKOFF_MS_CONFIG, 1000);
        // 在途请求数，幂等性要求在重试时不能有过多的未完成请求，否则可能会导致消息重复发送，开启幂时要求max.in.flight.requests.per.connection<=5
        properties.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, 5);

        // 设置事务id,  全局唯一
        properties.put(ProducerConfig.TRANSACTIONAL_ID_CONFIG, "tx-test");

        // 设置事务超时时间，超过这个时间没有提交事务，kafka会自动回滚事务，默认60000ms，最小10000ms
        properties.put(ProducerConfig.TRANSACTION_TIMEOUT_CONFIG, 30000);


        // 2. 创建生产者
        KafkaProducer<String, String> kafkaProducer = new KafkaProducer<>(properties);
        // 初始化事务，必须调用，否则后续的beginTransaction会抛出异常
        kafkaProducer.initTransactions();
        // 开启事务
        kafkaProducer.beginTransaction();
        // 3. 发送消息
        try {
            for (int i = 0; i < 10; i++) {
                // 模拟往两个topic中发送消息
                if (i%2==0){
                    ProducerRecord<String, String> record = new ProducerRecord<>("tx-topic", "hello tx-topic " + i);
                    // 默认异步发送
                    kafkaProducer.send(record);
                }else{
                    ProducerRecord<String, String> record = new ProducerRecord<>("tx-topic1", "hello tx-topic1 " + i);
                    // 默认异步发送
                    kafkaProducer.send(record);
                }
            }
            kafkaProducer.flush();
            //int a = 1/0;

            // 提交事务
            kafkaProducer.commitTransaction();


        } catch (Exception e) {
            // 终止事务
            kafkaProducer.abortTransaction();
            throw new RuntimeException(e);
        } finally {
            kafkaProducer.flush();
            kafkaProducer.close();
        }
    }
}
