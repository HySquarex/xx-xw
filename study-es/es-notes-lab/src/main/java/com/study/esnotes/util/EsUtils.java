package com.study.esnotes.util;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.indices.CreateIndexRequest;
import co.elastic.clients.elasticsearch.indices.CreateIndexResponse;
import lombok.Getter;
import org.elasticsearch.client.RequestOptions;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

@Component
public class EsUtils{
    @Getter
    public static ElasticsearchClient esClient;

    @Autowired
    public void setEsClient(ElasticsearchClient esClient) {
        this.esClient = esClient;
    }

    /**
     * 根据索引的json字符串创建索引
     * @param indexName 索引名称
     * @param indexJson 索引json
     * @return ack
     * @throws IOException
     */
    public static boolean createIndex(String indexName,String indexJson) throws IOException {
        try (InputStream is = new ByteArrayInputStream(indexJson.getBytes(StandardCharsets.UTF_8))){
            CreateIndexResponse response = esClient.indices().create(CreateIndexRequest.of(req ->
                    req.withJson(is).index(indexName)
            ));
            return response.acknowledged();
        }
    }


}
