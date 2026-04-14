package com.study.rocketmq.consumer;

import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyContext;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.remoting.protocol.heartbeat.MessageModel;

import java.util.List;

@Slf4j
public class PushConcurrentConsumer {
    public static void main(String[] args) throws MQClientException {
        // 初始化consumer，并设置consumer group name
        DefaultMQPushConsumer consumerGroup1 = new DefaultMQPushConsumer("consumer_group1");
        // 设置NameServer地址
        consumerGroup1.setNamesrvAddr("localhost:9876");
        // 订阅Topic和Tag，*代表订阅所有Tag
        consumerGroup1.subscribe("TopicTest", "*");

        // 可以设置消费模式，CLUSTERING表示集群模式，BROADCASTING表示广播模式，默认为CLUSTERING
        // 集群模式下，同一个consumer group中的多个consumer实例会平均分配消息进行消费，保证每条消息只被一个实例消费；
        // 广播模式下，同一个consumer group中的多个consumer实例都会消费同一条消息，适用于需要所有实例都处理消息的场景
        consumerGroup1.setMessageModel(MessageModel.CLUSTERING);

        // 注册一个消息监听器，处理消息
        consumerGroup1.registerMessageListener(new MessageListenerConcurrently() {
            @Override
            public ConsumeConcurrentlyStatus consumeMessage(List<MessageExt> msgs, ConsumeConcurrentlyContext context) {
                log.info("线程：{},接收到的消息：数量：{},消息数据：{}", Thread.currentThread().getName(), msgs.size(),msgs);
                return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
            }
        });
        consumerGroup1.start();
        log.info("Consumer started");
    }
}
