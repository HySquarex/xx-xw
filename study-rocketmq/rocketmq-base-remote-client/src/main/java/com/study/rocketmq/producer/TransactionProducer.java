package com.study.rocketmq.producer;

import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.client.producer.LocalTransactionState;
import org.apache.rocketmq.client.producer.TransactionListener;
import org.apache.rocketmq.client.producer.TransactionMQProducer;
import org.apache.rocketmq.client.producer.TransactionSendResult;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.common.message.MessageExt;
import org.jspecify.annotations.NonNull;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
public class TransactionProducer {
    public static void main(String[] args) throws MQClientException, InterruptedException {
        TransactionListener transactionListener = new TransactionListenerImpl();
        // 如果原来的生产者挂掉，事务回查会回查同一个组内的生产者
        TransactionMQProducer txProducer = new TransactionMQProducer("transactionProducerGroup");

        // 用于执行事务回查的逻辑
        ThreadPoolExecutor threadPoolExecutor = new ThreadPoolExecutor(2, 5, 100, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>(2000), new ThreadFactory() {
            private final AtomicLong threadNumber = new AtomicLong(1);

            @Override
            public Thread newThread(@NonNull Runnable r) {
                Thread thread = new Thread(r);
                thread.setName("tx-transaction-msg-thread-" + threadNumber.getAndIncrement());
                return thread;
            }
        });
        txProducer.setExecutorService(threadPoolExecutor);
        txProducer.setTransactionListener(transactionListener);
        txProducer.start();

        String[] tags = new String[]{"TagA", "TagB", "TagC", "TagD", "TagE"};
        for (int i = 0; i < 10; i++) {
            try {
                Message msg = new Message("TopicTest", tags[i % tags.length], ("Hello RocketMQ Transaction Message " + i).getBytes());
                TransactionSendResult sendResult = txProducer.sendMessageInTransaction(msg, null);
                log.info("事务消息发送结果：{}", sendResult);
                Thread.sleep(100);

            } catch (Exception e) {
                e.printStackTrace();
            }

            Thread.sleep(10000);
        }
    }

    public static class TransactionListenerImpl implements TransactionListener {
        private AtomicInteger transactionIndex = new AtomicInteger(0);

        private ConcurrentHashMap<String, Integer> localTrans = new ConcurrentHashMap<>();

        /**
         * 执行本地事务
         * @param msg Half(prepare) message
         * @param arg Custom business parameter
         * @return
         */
        @Override
        public LocalTransactionState executeLocalTransaction(Message msg, Object arg) {
            int andIncrement = transactionIndex.getAndIncrement();
            int state = andIncrement % 3;
            //模拟存储本地事务状态
            localTrans.put(msg.getTransactionId(), state);
            // 未知状态，broker会定期回查事务状态
            return LocalTransactionState.UNKNOW;
        }

        @Override
        public LocalTransactionState checkLocalTransaction(MessageExt msg) {
            Integer status = localTrans.get(msg.getTransactionId());
            switch ( status){
                case 0:
                    return LocalTransactionState.UNKNOW;
                case 1:
                    return LocalTransactionState.COMMIT_MESSAGE;
                case 2:
                    return LocalTransactionState.ROLLBACK_MESSAGE;
                default:
                    return LocalTransactionState.COMMIT_MESSAGE;
            }
        }
    }
}
