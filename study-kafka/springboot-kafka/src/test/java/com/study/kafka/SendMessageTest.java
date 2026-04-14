package com.study.kafka;

import cn.hutool.core.util.StrUtil;
import com.study.kafka.core.TopicConstant;
import com.study.kafka.producer.MyProducer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

@SpringBootTest
public class SendMessageTest {
    @Autowired
    private MyProducer myProducer;


    @Test
    public void testSendMessage() {
        for (int i = 0; i < 1000; i++) {
            myProducer.sendMessage(TopicConstant.TOPIC_TEST,UUID.randomUUID().toString(), "Hello Kafka!"+ UUID.randomUUID());
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

}
