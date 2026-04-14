package com.study.kafka.producer;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;

import java.util.Properties;

public class IdempotenceProducer {
    public static void main(String[] args) {
            /*
                1. 生产者幂等性是指在网络异常或重试机制触发时，确保消息只被写入一次。
                2. Kafka通过为每个生产者分配一个唯一的Producer ID，并为每条消息分配一个递增的序列号来实现幂等性。
                3. 当启用幂等性时，Kafka会自动处理重复消息，确保消费者只接收到一次消息。
                4. 启用幂等性可以防止由于网络问题或重试机制导致的重复消息，从而提高数据的一致性和可靠性。
            */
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



        // 2. 创建生产者
        KafkaProducer<String, String> kafkaProducer = new KafkaProducer<>(properties);
        // 3. 发送消息
        try {
            for (int i = 0; i < 10; i++) {
                ProducerRecord<String, String> record = new ProducerRecord<>("ide-topic", "hello ide-topic " + i);
                // 默认异步发送
                kafkaProducer.send(record);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            kafkaProducer.flush();
            kafkaProducer.close();

        }
    }
}
