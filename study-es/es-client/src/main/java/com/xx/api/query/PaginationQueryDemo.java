package com.xx.api.query;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.MatchAllQuery;
import com.xx.config.ESConfig;
import com.xx.entity.Bank;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

/**
 * 分页查询示例
 * 对查询结果进行分页处理
 * 
 * 示例DSL语句:
 * {
 *   "query": {
 *     "match_all": {}
 *   },
 *   "from": 0,
 *   "size": 3
 * }
 */
@Slf4j
public class PaginationQueryDemo {

    /**
     * 不使用Lambda表达式的分页查询实现
     *
     * @param client Elasticsearch客户端
     * @param from 起始位置
     * @param size 每页大小
     * @throws IOException IO异常
     */
    public static void paginationQueryWithoutLambda(ElasticsearchClient client, int from, int size) throws IOException {
        System.out.println("=== Pagination Query 不使用 Lambda (From: " + from + ", Size: " + size + ") ===");

        // 构建MatchAll查询
        MatchAllQuery matchAllQuery = new MatchAllQuery.Builder().build();
        Query query = new Query.Builder().matchAll(matchAllQuery).build();

        // 构建搜索请求
        SearchRequest searchRequest = new SearchRequest.Builder()
                .index("bank")
                .query(query)
                .from(from)
                .size(size)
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
                    ", Account Number: " + bank.getAccountNumber());
        }
    }

    /**
     * 使用Lambda表达式的分页查询实现
     *
     * @param client Elasticsearch客户端
     * @param from 起始位置
     * @param size 每页大小
     * @throws IOException IO异常
     */
    public static void paginationQueryWithLambda(ElasticsearchClient client, int from, int size) throws IOException {
        System.out.println("=== Pagination Query 使用 Lambda (From: " + from + ", Size: " + size + ") ===");

        SearchResponse<Bank> response = client.search(s -> s
                        .index("bank")
                        .query(q -> q
                                .matchAll(m -> m))
                        .from(from)
                        .size(size)
                , Bank.class);

        // 打印DSL语句
        log.info("DSL语句: {}", response.toString());

        // 处理结果
        System.out.println("查询到 " + response.hits().total().value() + " 条记录");
        for (Hit<Bank> hit : response.hits().hits()) {
            Bank bank = hit.source();
            System.out.println("ID: " + hit.id() + ", Name: " + bank.getFirstname() + " " + bank.getLastname() +
                    ", Account Number: " + bank.getAccountNumber());
        }
    }

    public static void main(String[] args) throws IOException {
        ElasticsearchClient client = ESConfig.getClient();

        // 第一页数据 (从0开始，取3条)
        paginationQueryWithoutLambda(client, 0, 3);

        System.out.println("----------------------------------------");

        // 第二页数据 (从3开始，取3条)
        paginationQueryWithLambda(client, 3, 3);

        client.close();
    }
}