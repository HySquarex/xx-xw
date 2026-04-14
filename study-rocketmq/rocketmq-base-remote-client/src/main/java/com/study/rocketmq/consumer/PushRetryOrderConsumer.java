package com.study.rocketmq.consumer;

import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyContext;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerOrderly;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.remoting.protocol.heartbeat.MessageModel;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
public class PushRetryOrderConsumer {
    public static void main(String[] args) throws MQClientException {
        // 初始化consumer，并设置consumer group name
        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer("push_order_consumer_group");
        // 设置NameServer地址
        consumer.setNamesrvAddr("localhost:9876");
        // 订阅Topic和Tag，*代表订阅所有Tag
        consumer.subscribe("TopicTest", "*");

        // 可以设置消费模式，CLUSTERING表示集群模式，BROADCASTING表示广播模式，默认为CLUSTERING
        // 集群模式下，同一个consumer group中的多个consumer实例会平均分配消息进行消费，保证每条消息只被一个实例消费；
        // 广播模式下，同一个consumer group中的多个consumer实例都会消费同一条消息，适用于需要所有实例都处理消息的场景
        consumer.setMessageModel(MessageModel.CLUSTERING);

        // 设置消息最大重试次数
        consumer.setMaxReconsumeTimes(10);

        // 设置消息重试间隔时间，这个设置自在顺序消息消费中生效
        // 顺序消息和并发消息的重试机制不一样，顺序消息是在本地进行重试，直到达到最大重试次数
        // 并发消费消费失败后会将消费失败的消息重新投递回服务端，再等待服务端重新投递回来，在这期间会正常消费队列后面的消息
        // 并发消费失败后并不是投递回原Topic，而是投递到一个特殊Topic，其命名为%RETRY%ConsumerGroupName，
        // 集群模式下并发消费每一个ConsumerGroup会对应一个特殊Topic，并会订阅该Topic
        consumer.setSuspendCurrentQueueTimeMillis(5000);

        // 注册一个消息监听器，处理消息
        consumer.registerMessageListener(new MessageListenerOrderly() {

            @Override
            public ConsumeOrderlyStatus consumeMessage(List<MessageExt> msgs, ConsumeOrderlyContext context) {
                log.info("线程id: {},收到消息数量：{},消息内容：{}",Thread.currentThread().getName(), msgs.size(), msgs);
                return ConsumeOrderlyStatus.SUSPEND_CURRENT_QUEUE_A_MOMENT;
            }
        });
        consumer.start();
        log.info("Consumer started");
    }
}
