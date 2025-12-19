package com.xx.api;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.RangeQuery;
import com.xx.config.ESConfig;
import com.xx.entity.Bank;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

/**
 * Range范围查询示例
 * 查询某个字段在指定范围内的文档
 */
@Slf4j
public class RangeQueryDemo {
    /**
     * 不使用Lambda表达式的Range查询实现
     *
     * @param client Elasticsearch客户端
     * @throws IOException IO异常
     */
    public static void rangeQueryWithoutLambda(ElasticsearchClient client) throws IOException {
        System.out.println("=== Range Query 不使用 Lambda ===");

        // 构建Range查询 (修复Elasticsearch 8.x版本中的语法)
        RangeQuery rangeQuery = RangeQuery.of(r -> r
                .term(t->t.field("age").gte("20")
                        .lte("40"))
                );

        Query query = new Query.Builder()
                .range(rangeQuery)
                .build();

        // 构建搜索请求
        SearchRequest searchRequest = new SearchRequest.Builder()
                .index("bank")
                .query(query)
                .build();

        // 打印DSL语句
        log.info("DSL语句: {}", searchRequest.toString());

        // 执行查询
        SearchResponse<Bank> response = client.search(searchRequest, Bank.class);

        // 处理结果
        System.out.println("查询到 " + response.hits().total().value() + " 条记录");
        for (Hit<Bank> hit : response.hits().hits()) {
            System.out.println("ID: " + hit.id() + ", Age: " + hit.source().getAge() + ", Name: " + 
                               hit.source().getFirstname() + " " + hit.source().getLastname());
        }
    }

    /**
     * 使用Lambda表达式的Range查询实现
     *
     * @param client Elasticsearch客户端
     * @throws IOException IO异常
     */
    public static void rangeQueryWithLambda(ElasticsearchClient client) throws IOException {
        System.out.println("=== Range Query 使用 Lambda ===");

        SearchResponse<Bank> response = client.search(s -> s
                        .index("bank")
                        .query(q -> q
                                .range(r -> r
                                        .term(t -> t
                                                .field("age")
                                                .gte("20")
                                                .lte("40"))

                                )
                        )
                , Bank.class);

        // 打印DSL语句
        log.info("DSL语句: {}", response.toString());

        // 处理结果
        System.out.println("查询到 " + response.hits().total().value() + " 条记录");
        for (Hit<Bank> hit : response.hits().hits()) {
            System.out.println("ID: " + hit.id() + ", Age: " + hit.source().getAge() + ", Name: " + 
                               hit.source().getFirstname() + " " + hit.source().getLastname());
        }
    }

    public static void main(String[] args) throws IOException {
        ElasticsearchClient client = ESConfig.getClient();

        // 执行不使用Lambda的查询
        rangeQueryWithoutLambda(client);

        System.out.println("----------------------------------------");

        // 执行使用Lambda的查询
        rangeQueryWithLambda(client);

        client.close();
    }
}