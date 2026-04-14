package com.study.kafka.consumer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.TopicPartition;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.kafka.annotation.PartitionOffset;

/**
 * 指定分区消费 + 初始偏移量
 * 适用于严格顺序消费场景
 */
//@Component
public class PartitionConsumerExample {

    @KafkaListener(
            topicPartitions = {
                    @TopicPartition(
                            topic = "topic-partition",
                            partitions = {"0", "1"}, // 指定监听分区0、1
                            partitionOffsets = @PartitionOffset(
                                    partition = "1",
                                    initialOffset = "0" // 分区1从偏移量0开始消费
                            )
                    )
            },
            groupId = "group-partition"
    )
    public void partitionConsume(ConsumerRecord<String, String> record, Acknowledgment ack) {
        System.out.println("指定分区消费：" + record.partition() + "，消息：" + record.value());
        ack.acknowledge();
    }
}