package com.study.kafka.consumer;

import com.study.kafka.core.TopicConstant;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;


import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class MyConsumer {

    /**
     * @KafkaListener(groupId = "testGroup", topicPartitions = {
     *             @TopicPartition(topic = "topic1", partitions = {"0", "1"}),
     *             @TopicPartition(topic = "topic2", partitions = "0",
     *                     partitionOffsets = @PartitionOffset(partition = "1", initialOffset = "100"))
     *     },concurrency = "6")
     *  //concurrency就是同组下的消费者个数，就是并发消费数，必须小于等于分区总数
     * @param record
     */
    //@KafkaListener(topics = TopicConstant.TOPIC_TEST, groupId = "tx-topic-group")
    public void listen(ConsumerRecord<String ,String> record, Acknowledgment ack) {
        String value = record.value();
        String key = record.key();
        log.info("消费者收到消息: topic={}, partition={}, offset={}, key={}, value={}", record.topic(), record.partition(), record.offset(), key, value);

        // 手动提交ack
        ack.acknowledge();
    }


    /**
     * @KafkaListener(groupId = "testGroup", topicPartitions = {
     *             @TopicPartition(topic = "topic1", partitions = {"0", "1"}),
     *             @TopicPartition(topic = "topic2", partitions = "0",
     *                     partitionOffsets = @PartitionOffset(partition = "1", initialOffset = "100"))
     *     },concurrency = "6")
     *  //concurrency就是同组下的消费者个数，就是并发消费数，必须小于等于分区总数
     * @param records
     */
    @KafkaListener(topics = TopicConstant.TOPIC_TEST, groupId = "batch-consumer-group", batch = "true",concurrency = "10")
    public void batchHandlerListener(List<ConsumerRecord<String ,String>> records, Acknowledgment ack) {
        log.info("批量消费: {}", records.size());
        for (ConsumerRecord<String, String> record : records) {
            String value = record.value();
            String key = record.key();
            log.info("消费者收到消息: topic={}, partition={}, offset={}, key={}, value={}", record.topic(), record.partition(), record.offset(), key, value);
        }
        // 手动提交ack
        ack.acknowledge();
    }
}
