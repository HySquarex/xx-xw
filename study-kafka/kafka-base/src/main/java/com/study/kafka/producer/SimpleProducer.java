package com.study.kafka.producer;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;

import java.util.Properties;

public class SimpleProducer {
    public static void main(String[] args) throws InterruptedException {
        // 1. 配置
        Properties properties = new Properties();
// bootstrap.servers kafka集群地址 host1:port1,host2:port2 ....
        properties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "127.0.0.1:9092");
// key.deserializer 消息key序列化方式
        properties.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
// value.deserializer 消息体序列化方式
        properties.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());

        // ack 配置 0，1 -1 ，0表示不等待ack，1表示leader ack，-1表示isr ack, -1和all等价，表示isr副本都ack才算消息发送成功，保证消息不丢失，但吞吐量较低
        properties.put(ProducerConfig.ACKS_CONFIG, "all");
        // 重试次数，默认0
        properties.put(ProducerConfig.RETRIES_CONFIG, 3);
        // 重试间隔时间，默认100ms
        properties.put(ProducerConfig.RETRY_BACKOFF_MS_CONFIG, 1000);
        // 批量发送消息的大小，默认16kb
        properties.put(ProducerConfig.BATCH_SIZE_CONFIG, 16384);
        // 批量发送消息的等待时间，默认0,来一条发送一条
        properties.put(ProducerConfig.LINGER_MS_CONFIG, 0);

        // 开启幂等性，默认开启，保证消息的精确一次性，开启幂等性需要同时保证 ack=all,retries>0, max.in.flight.requests.per.connection<=5,如果存在冲突会抛出异常
        properties.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG,true);


        // 2. 创建生产者
        KafkaProducer<String, String> kafkaProducer = new KafkaProducer<>(properties);
        // 3. 发送消息
        try {
            for (int i = 0; i < 10; i++) {
                ProducerRecord<String, String> record = new ProducerRecord<>("simple-topic", "hello kafka " + i);
                // 默认异步发送
                kafkaProducer.send(record);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }finally {
            // 因为是异步发送，所以如果调用send方法之后立刻结束可能导致消息在缓冲区中二无法真正发送，需要调用flush方法或者close方法来保证消息发送
            kafkaProducer.flush();
            kafkaProducer.close();
        }



    }
}
