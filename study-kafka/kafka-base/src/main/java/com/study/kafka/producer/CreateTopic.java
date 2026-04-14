package com.study.kafka.producer;

import cn.hutool.core.collection.ListUtil;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ExecutionException;

public class CreateTopic {
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        // 1. 配置
        Properties properties = new Properties();
        // bootstrap.servers kafka集群地址 host1:port1,host2:port2 ....
        properties.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, "127.0.0.1:9092");
        Admin admin = AdminClient.create(properties);
        NewTopic newTopic = new NewTopic("test", 1, (short) 1);
        // 异步创建
        CreateTopicsResult topics = admin.createTopics(List.of(newTopic));
        // 同步等待创建结果
        topics.all().get();


        // 手动关闭客户端，会等待请求结束后关闭，如果不调用close方法，上面没有同步等待创建结果，会导致topic 创建不出来
        admin.close();
    }
}
