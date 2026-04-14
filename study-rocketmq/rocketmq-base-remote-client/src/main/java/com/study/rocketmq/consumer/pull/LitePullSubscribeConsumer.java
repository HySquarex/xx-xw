package com.study.rocketmq.consumer.pull;

import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultLitePullConsumer;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.common.message.MessageExt;

import java.util.List;

@Slf4j
public class LitePullSubscribeConsumer {
    /**
     * lite pull 消费者的 Subscribe模式，如果不额外 设置会自动提交消费点位
     * @param args
     * @throws MQClientException
     */
    public static void main(String[] args) throws MQClientException {
        DefaultLitePullConsumer consumer = new DefaultLitePullConsumer("lite_pull_consumer_group");
        consumer.subscribe("TopicTest", "*");
        consumer.setNamesrvAddr("localhost:9876");
        consumer.setPullBatchSize(50);
        // 设置是否自动提交消费点位，默认是true，如果设置为false，则需要手动提交消费点位，适用于需要精确控制消费点位的场景
        consumer.setAutoCommit(false);
        consumer.start();
         while (true) {
             List<MessageExt> pollResult = consumer.poll();
             log.info("拉取到的消息数量：{}", pollResult.size());
             for (MessageExt messageExt : pollResult) {
                 log.info("拉取到的消息：{}", messageExt);
             }
             // 提交消费点位
             consumer.commit();
         }

         //consumer.shutdown();

    }
}
