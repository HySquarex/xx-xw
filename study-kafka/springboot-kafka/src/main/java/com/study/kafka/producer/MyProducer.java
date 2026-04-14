package com.study.kafka.producer;

import lombok.AllArgsConstructor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
@AllArgsConstructor
public class MyProducer {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private static final Logger logger = LoggerFactory.getLogger(MyProducer.class);

    public void sendSyncMessage(String topic, String message) {
        try {
            SendResult<String, String> sendResult = kafkaTemplate.send(topic, message).get();
            RecordMetadata recordMetadata = sendResult.getRecordMetadata();
            logger.info("同步消息发送成功: topic={}, message={},recordMetadata:{}", topic, message, recordMetadata);
        } catch (Exception e) {
            logger.error("同步消息发送失败: topic={}, message={}", topic, message, e);
        }
    }

    public void sendMessage(String topic, String message) {
        try {
            CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(topic, message);
            future.whenComplete((result, ex) -> {
                if (ex == null) {
                    RecordMetadata recordMetadata = result.getRecordMetadata();
                    logger.info("消息发送成功: topic={}, message={},recordMetadata:{}", topic, message, recordMetadata);
                } else {
                    logger.error("消息发送失败: topic={}, message={}", topic, message, ex);
                }
            });
            logger.info("消息发送成功: topic={}, message={}", topic, message);
        } catch (Exception e) {
            logger.error("异步消息发送失败: topic={}, message={}", topic, message, e);
        }
    }

    public void sendMessage(ProducerRecord<String, String> record) {
        CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(record);
        future.whenComplete((result, ex) -> {
            if (ex == null) {
                RecordMetadata recordMetadata = result.getRecordMetadata();
                logger.info("消息发送成功: topic={}, message={},recordMetadata:{}", record.topic(), record.value(), recordMetadata);
            } else {
                logger.error("消息发送失败: topic={}, message={}", record.topic(), record.value(), ex);
            }
        });
    }


    public void sendMessage(Message<String> message){
        CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(message);
        future.whenComplete((result, ex) -> {
            if (ex == null) {
                RecordMetadata recordMetadata = result.getRecordMetadata();
                logger.info("消息发送成功: topic={}, message={},recordMetadata:{}", message.getHeaders().get("kafka_receivedTopic"), message.getPayload(), recordMetadata);
            } else {
                logger.error("消息发送失败: topic={}, message={}", message.getHeaders().get("kafka_receivedTopic"), message.getPayload(), ex);
            }
        });
    }

    public void sendMessage(String topic, String key, String message) {
        CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(topic, key, message);
        future.whenComplete((result, ex) -> {
            if (ex == null) {
                RecordMetadata recordMetadata = result.getRecordMetadata();
                logger.info("消息发送成功: topic={}, message={},recordMetadata:{}", topic, message, recordMetadata);
            } else {
                logger.error("消息发送失败: topic={}, message={}", topic, message, ex);
            }
        });
     }

     public void sendMessage(String topic, Integer partition, String key, String message) {
        CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(topic, partition, key, message);
        future.whenComplete((result, ex) -> {
            if (ex == null) {
                RecordMetadata recordMetadata = result.getRecordMetadata();
                logger.info("消息发送成功: topic={}, message={},recordMetadata:{}", topic, message, recordMetadata);
            } else {
                logger.error("消息发送失败: topic={}, message={}", topic, message, ex);
            }
        });
     }

     public void sendMessage(String topic, Integer partition, Long timestamp, String key, String message) {
        CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(topic,partition,timestamp, key, message);
        future.whenComplete((result, ex) -> {
            if (ex == null) {
                RecordMetadata recordMetadata = result.getRecordMetadata();
                logger.info("消息发送成功: topic={}, message={},recordMetadata:{}", topic, message, recordMetadata);
            } else {
                logger.error("消息发送失败: topic={}, message={}", topic, message, ex);
            }
        });
     }
}
