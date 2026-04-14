package com.study.rocketmq.consumer;

import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.MessageSelector;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyContext;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerOrderly;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.remoting.protocol.heartbeat.MessageModel;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
public class PushFilterConsumer {
    public static void main(String[] args) throws MQClientException {
        // 初始化consumer，并设置consumer group name
        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer("push_order_consumer_group");
        // 设置NameServer地址
        consumer.setNamesrvAddr("localhost:9876");


        // 订阅Topic和Tag，*代表订阅所有Tag
        //consumer.subscribe("TopicTest", "*");
        // 订阅Topic和Tag，TagA
        //consumer.subscribe("TopicTest", "TagA");
        // 订阅Topic和Tag，TagA和TagB
        consumer.subscribe("TopicTest", "TagA || TagB");
        // 订阅Topic和Tag，TagA和TagB，并且属性a在0到3之间   属性值在生产端设置
        consumer.subscribe("TopicTest", MessageSelector.bySql("a between 0 and 3 and TAGS is not nul and TAGS in ('TagA','TagB')"));






        // 可以设置消费模式，CLUSTERING表示集群模式，BROADCASTING表示广播模式，默认为CLUSTERING
        // 集群模式下，同一个consumer group中的多个consumer实例会平均分配消息进行消费，保证每条消息只被一个实例消费；
        // 广播模式下，同一个consumer group中的多个consumer实例都会消费同一条消息，适用于需要所有实例都处理消息的场景
        consumer.setMessageModel(MessageModel.CLUSTERING);

        // 注册一个消息监听器，处理消息
        consumer.registerMessageListener(new MessageListenerOrderly() {
            AtomicLong consumeTimes = new AtomicLong(0);
            @Override
            public ConsumeOrderlyStatus consumeMessage(List<MessageExt> msgs, ConsumeOrderlyContext context) {
                log.info("线程id: {},收到消息数量：{},消息内容：{}",Thread.currentThread().getName(), msgs.size(), msgs);
                long l = this.consumeTimes.incrementAndGet();
                if (l % 2 == 0) {
                    return ConsumeOrderlyStatus.SUCCESS;
                } else if (l % 5 == 0) {
                    context.setSuspendCurrentQueueTimeMillis(3000);
                    return ConsumeOrderlyStatus.SUSPEND_CURRENT_QUEUE_A_MOMENT;
                }
                return ConsumeOrderlyStatus.SUCCESS;
            }
        });
        consumer.start();
        log.info("Consumer started");
    }
}
