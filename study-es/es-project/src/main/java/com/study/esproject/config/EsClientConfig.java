package com.study.esproject.config;

import co.elastic.clients.elasticsearch.ElasticsearchAsyncClient;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author hanyangyang
 * @since 2026/1/1
 **/
@ConfigurationProperties(prefix = "es")
public class EsClientConfig {

    private String host;

    @Bean
    public ElasticsearchClient elasticsearchClient(RestClient restClient){
        HttpHost httpHost = HttpHost.create(host);
        RestClient build = RestClient.builder(httpHost).build();

        // 创建序列化类
        ObjectMapper objectMapper = new ObjectMapper();
        JacksonJsonpMapper jacksonJsonpMapper = new JacksonJsonpMapper(objectMapper);

        // 创建传输层
        ElasticsearchTransport elasticsearchTransport = new RestClientTransport(restClient,jacksonJsonpMapper);

        // 创建客户端
        ElasticsearchClient elasticsearchClient = new ElasticsearchClient(elasticsearchTransport);
        return elasticsearchClient;
    }

}
