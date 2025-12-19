package com.xx.api;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch.core.search.HitsMetadata;
import co.elastic.clients.elasticsearch.security.User;
import com.xx.config.ESConfig;
import com.xx.entity.Bank;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.List;

@Slf4j
public class SearchAll {
    public static void main(String[] args) throws IOException {
        ElasticsearchClient client = ESConfig.getClient();
        // 1. 创建一个空的 SearchRequest（不设置 query、from、size 等）
        SearchRequest request = new SearchRequest.Builder()
                .index("bank") // 必须指定索引，否则会搜所有索引（不推荐）
                .build();
        
        // 打印DSL语句
        log.info("DSL语句: {}", request.toString());
        
        SearchResponse<Bank> response = client.search(request, Bank.class);
        for (Hit<Bank> hit : response.hits().hits()) {
            System.out.println("ID: " + hit.id());
            System.out.println("Score: " + hit.score());
            System.out.println("User: " + hit.source());
            System.out.println("====================================");
        }
        client.close();
    }
}