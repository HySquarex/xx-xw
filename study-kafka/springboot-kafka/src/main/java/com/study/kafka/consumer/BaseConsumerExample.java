package com.study.kafka.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * 基础单条消费
 * 每次只消费1条消息
 */
//@Component
public class BaseConsumerExample {

    /**
     * 基础单条消费
     * @param record 单条消息
     * @param ack 手动提交偏移量
     */
    @KafkaListener(
            topics = "topic-single",
            groupId = "group-single",
            concurrency = "2" // 并发线程数，不超过分区数
    )
    public void singleConsume(ConsumerRecord<String, String> record, Acknowledgment ack) {
        // 1. 消费业务逻辑
        System.out.println("单条消费：" + record.value());

        // 2. 手动提交偏移量
        ack.acknowledge();
    }
}