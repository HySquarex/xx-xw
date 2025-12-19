package com.xx.api;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch._types.query_dsl.*;
import com.xx.config.ESConfig;
import com.xx.entity.Bank;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.List;

/**
 * Bool复合查询示例
 * 组合多个查询条件
 */
@Slf4j
public class BoolQueryDemo {

    /**
     * 不使用Lambda表达式的Bool查询实现
     *
     * @param client Elasticsearch客户端
     * @throws IOException IO异常
     */
    public static void boolQueryWithoutLambda(ElasticsearchClient client) throws IOException {
        System.out.println("=== Bool Query 不使用 Lambda ===");

        // 构建Term查询条件 (gender = "M") (修复Elasticsearch 8.x版本中的语法)
        TermQuery genderQuery = TermQuery.of(t -> t
                .field("gender")
                .value("M"));

        // 构建Range查询条件 (age >= 30 AND age <= 50) (修复Elasticsearch 8.x版本中的语法)
        RangeQuery ageQuery = RangeQuery.of(r -> r
                .term(t -> t
                .field("age")
                .gte("30")
                .lte("50")));

        // 构建Bool查询
        BoolQuery boolQuery = new BoolQuery.Builder()
                .must(new Query.Builder().term(genderQuery).build())
                .must(new Query.Builder().range(ageQuery).build())
                .build();

        Query query = new Query.Builder()
                .bool(boolQuery)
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
            Bank bank = hit.source();
            System.out.println("ID: " + hit.id() + ", Name: " + bank.getFirstname() + " " + bank.getLastname() +
                    ", Gender: " + bank.getGender() + ", Age: " + bank.getAge());
        }
    }

    /**
     * 使用Lambda表达式的Bool查询实现
     *
     * @param client Elasticsearch客户端
     * @throws IOException IO异常
     */
    public static void boolQueryWithLambda(ElasticsearchClient client) throws IOException {
        System.out.println("=== Bool Query 使用 Lambda ===");

        SearchResponse<Bank> response = client.search(s -> s
                        .index("bank")
                        .query(q -> q
                                .bool(b -> b
                                        .must(m -> m
                                                .term(t -> t
                                                        .field("gender")
                                                        .value("M")
                                                )
                                        )
                                        .must(m -> m
                                                .range(r -> r
                                                        .term(t -> t

                                                        .field("age")
                                                        .gte("30")
                                                        .lte("50")
                                                )
                                                )
                                        )
                                )
                        )
                , Bank.class);

        // 打印DSL语句
        log.info("DSL语句: {}", response.toString());

        // 处理结果
        System.out.println("查询到 " + response.hits().total().value() + " 条记录");
        for (Hit<Bank> hit : response.hits().hits()) {
            Bank bank = hit.source();
            System.out.println("ID: " + hit.id() + ", Name: " + bank.getFirstname() + " " + bank.getLastname() +
                    ", Gender: " + bank.getGender() + ", Age: " + bank.getAge());
        }
    }

    public static void main(String[] args) throws IOException {
        ElasticsearchClient client = ESConfig.getClient();

        // 执行不使用Lambda的查询
        boolQueryWithoutLambda(client);

        System.out.println("----------------------------------------");

        // 执行使用Lambda的查询
        boolQueryWithLambda(client);

        client.close();
    }
}