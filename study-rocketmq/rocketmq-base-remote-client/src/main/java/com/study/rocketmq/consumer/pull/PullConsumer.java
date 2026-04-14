package com.study.rocketmq.consumer.pull;

import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPullConsumer;
import org.apache.rocketmq.client.consumer.PullResult;
import org.apache.rocketmq.client.consumer.PullStatus;
import org.apache.rocketmq.client.exception.MQBrokerException;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.common.message.MessageQueue;
import org.apache.rocketmq.remoting.exception.RemotingException;

import java.util.Set;

@Slf4j
public class PullConsumer {
    public static void main(String[] args) throws MQClientException, MQBrokerException, RemotingException, InterruptedException {
        DefaultMQPullConsumer consumer = new DefaultMQPullConsumer("pull_consumer_group");
        consumer.setNamesrvAddr("localhost:9876");
        consumer.start();
        // 可以通过该方法获取所有的队列，然后挑选队列进行消费，也可以使用下面的方式，自己手动创建
        //Set<MessageQueue> queueSet =  consumer.fetchSubscribeMessageQueues("TopicTest");

        // 创建队列,本质上是通过MessageQueue对象来映射到具体topic的队列上，以便消费
        MessageQueue mq = new MessageQueue();
        // 设置队列所属的topic
        mq.setTopic("TopicTest");
        // 设置队列所属的brokerName，RocketMQ会根据brokerName找到对应的broker地址进行消费
        mq.setBrokerName("broker-a");
        // 设置队列的id，队列的id从0开始，RocketMQ会根据队列id找到对应的队列进行消费
        mq.setQueueId(0);
        // 开始offset
        long offset = 0;
        while (true) {
            // 拉取消息，参数分别是：队列对象、消息过滤表达式（目前只支持tag过滤，*表示不过滤）、开始offset、拉取消息的数量
            PullResult pullResult = consumer.pull(mq, "*", offset, 32);
            if (PullStatus.FOUND.equals(pullResult.getPullStatus())) {
                log.info("拉取到的消息数量：{}", pullResult.getMsgFoundList().size());
                pullResult.getMsgFoundList().forEach(msg -> {
                    log.info("消息内容：{}", msg);
                });
                // 提交 offset，告诉RocketMQ，该队列已经消费到该offset位置
                consumer.updateConsumeOffset(mq, pullResult.getNextBeginOffset());
                offset = pullResult.getNextBeginOffset();
            }
         }

        //consumer.shutdown();

    }
}
