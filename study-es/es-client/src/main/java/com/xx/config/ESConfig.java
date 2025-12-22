package com.xx.config;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.InfoResponse;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.elasticsearch.client.RestClient;

import java.io.IOException;

@Slf4j
public class ESConfig {

    public static String CLOUDID = "your-cloud-id"; // 可选：如果你有 Cloud ID，也可以用另一种方式
    public static String ESURL = "https://2b21e16877c14eb5a7d432bce19d8deb.asia-southeast1.gcp.elastic-cloud.com"; // 替换为你自己的地址
    public static String USERNAME = "elastic";
    public static String PASSWORD = "n50fdnXVGAj7rjGqxK1l0979"; // 在 Cloud 控制台获取

    public static ElasticsearchClient getClient() {
        // 创建凭证提供者
        final BasicCredentialsProvider credentialsProvider = new BasicCredentialsProvider();
        credentialsProvider.setCredentials(AuthScope.ANY,
                new UsernamePasswordCredentials(USERNAME,PASSWORD));


        HttpHost httpHost = HttpHost.create(ESConfig.ESURL); // 自动识别 https 和 443,如果是ip+端口号可以采用 new HttpHost的方式
        // 通过http地址和端口号构建连接
        // 创建 RestClient
        RestClient restClient = RestClient.builder(httpHost)
                .setHttpClientConfigCallback(httpClientBuilder ->
                        httpClientBuilder.setDefaultCredentialsProvider(credentialsProvider))
                // 如果你遇到 SSL 问题（一般不会），可临时禁用验证（仅测试！）
                // .setSSLHostnameVerifier((hostname, session) -> true)
                .build();


        // 按照cloud id 构建连接
        //RestClient.builder("My_deployment:YXNpYS1zb3V0aGVhc3QxLmdjcC5lbGFzdGljLWNsb3VkLmNvbTo0NDMkMmIyMWUxNjg3N2MxNGViNWE3ZDQzMmJjZTE5ZDhkZWIkYTNlODQ0ZThkMzQ3NDlkYzhhNDExNWIxYTUyMzdmNmU=");

        // 创建自定义 ObjectMapper
        ObjectMapper objectMapper = new ObjectMapper();
        // 定义json序列和和返回序列的策略，序列化成json的时候下划线命名，反序列化的时候转驼峰
        // 如果不加，需要在实体类上使用@JsonPropery注解来指定json的key
        objectMapper.setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);

        // 用它创建 JsonpMapper
        JacksonJsonpMapper jsonpMapper = new JacksonJsonpMapper(objectMapper);


        // 创建传输层
        ElasticsearchTransport transport = new RestClientTransport(
                restClient, jsonpMapper);
        // 创建日志传输层
        LoggingTransport loggingTransport = new LoggingTransport(transport);

        // 创建客户端 （使用日志传输层，如果需要打印日志，更推荐直接打印searchRequest）
        ElasticsearchClient client = new ElasticsearchClient(loggingTransport);

        // 使用 client...
        // 测试连接
        InfoResponse info = null;
        try {
            info = client.info();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        log.info("ES连接已建立, version: {},使用后请记得关闭连接", info.version().number());
        return client;
    }


}