package com.study.rocketmq.consumer.pull;

import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultLitePullConsumer;
import org.apache.rocketmq.client.consumer.LitePullConsumer;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.common.message.MessageQueue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Slf4j
public class LitePullAssignConsumer {
    /**
     * lite pull 消费者的 Assign模式
     * @param args
     * @throws MQClientException
     */
    public static void main(String[] args) throws MQClientException {
        DefaultLitePullConsumer consumer = new DefaultLitePullConsumer("lite_pull_assign_consumer_group");
        consumer.setNamesrvAddr("localhost:9876");
        consumer.setPullBatchSize(50);
        consumer.setAutoCommit(false);
        // 启动消费者
        consumer.start();


        // 获取队列，需要先启动消费者
        Collection<MessageQueue> topicTestQuenue = consumer.fetchMessageQueues("TopicTest");
        // 分配当前消费者消费前一半的队列
        List<MessageQueue> assignQueues = new ArrayList<>(topicTestQuenue).subList(0, topicTestQuenue.size() / 2);
        consumer.assign(assignQueues);
        //将第一个队列拉取的位点设置从10开始
        consumer.seek(assignQueues.get(0), 10);

         while (true) {
             List<MessageExt> pollResult = consumer.poll();
             log.info("拉取到的消息数量：{}", pollResult.size());
             for (MessageExt messageExt : pollResult) {
                 log.info("拉取到的消息：{}", messageExt);
             }
             consumer.commitSync();
         }

         //consumer.shutdown();

    }
}
