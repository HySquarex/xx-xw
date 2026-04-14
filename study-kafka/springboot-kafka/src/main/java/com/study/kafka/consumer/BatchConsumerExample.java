package com.study.kafka.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 批量消费
 * 每次消费一批消息，性能更高
 */
//@Component
public class BatchConsumerExample {

    /**
     * 批量消费
     * @param records 批量消息
     * @param ack 手动提交偏移量
     */
    @KafkaListener(
            topics = "topic-batch",
            groupId = "group-batch",
            concurrency = "3",
            batch = "true" // 开启批量消费，覆盖全局配置
    )
    public void batchConsume(List<ConsumerRecord<String, String>> records, Acknowledgment ack) {
        // 1. 批量处理业务逻辑
        System.out.println("批量消费，消息条数：" + records.size());
        records.forEach(record -> {
            System.out.println("消息内容：" + record.value());
        });

        // 2. 批量提交偏移量
        ack.acknowledge();
    }
}