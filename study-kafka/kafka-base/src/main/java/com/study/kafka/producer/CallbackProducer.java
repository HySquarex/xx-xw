package com.study.kafka.producer;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.serialization.StringSerializer;

import java.util.Properties;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

@Slf4j
public class CallbackProducer {
    public static void main(String[] args) {
        // 1. 配置
        Properties properties = new Properties();
// bootstrap.servers kafka集群地址 host1:port1,host2:port2 ....
        properties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "127.0.0.1:9092");
// key.deserializer 消息key序列化方式
        properties.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
// value.deserializer 消息体序列化方式
        properties.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());

        // 2. 创建生产者
        KafkaProducer<String, String> kafkaProducer = new KafkaProducer<>(properties);
        // 3. 发送消息

        try {
            for (int i = 0; i < 10; i++) {
                ProducerRecord<String, String> record = new ProducerRecord<>("callback-test-topic", "hello callback-test-topic " + i);
                Future<RecordMetadata> future = kafkaProducer.send(record, new Callback() {
                    @Override
                    public void onCompletion(RecordMetadata metadata, Exception exception) {
                        if (exception != null) {
                            // 发送失败
                            log.error("消息发送失败" ,exception);
                        } else {
                            // 发送成功
                            log.info("消息发送成功topic: {}, partition: {}, offset: {}", metadata.topic(), metadata.partition(), metadata.offset());
                        }
                    }
                });
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            kafkaProducer.flush();
            kafkaProducer.close();
        }
    }
}
