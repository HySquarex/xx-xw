package com.xx.api.query;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.TermQuery;
import com.xx.config.ESConfig;
import com.xx.entity.Bank;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

/**
 * Term查询示例
 * 匹配某个字段的精确值
 * 
 * 示例DSL语句:
 * {
 *   "query": {
 *     "term": {
 *       "gender": "M"
 *     }
 *   }
 * }
 */
@Slf4j
public class TermQueryDemo {

    /**
     * 不使用Lambda表达式的Term查询实现
     *
     * @param client Elasticsearch客户端
     * @throws IOException IO异常
     */
    public static void termQueryWithoutLambda(ElasticsearchClient client) throws IOException {
        System.out.println("=== Term Query 不使用 Lambda ===");

        // 构建Term查询 (完全不使用Lambda表达式)
        TermQuery.Builder termQueryBuilder = new TermQuery.Builder();
        termQueryBuilder.field("gender");
        termQueryBuilder.value("M");
        TermQuery termQuery = termQueryBuilder.build();

        Query.Builder queryBuilder = new Query.Builder();
        queryBuilder.term(termQuery);
        Query query = queryBuilder.build();

        // 构建搜索请求
        SearchRequest.Builder searchRequestBuilder = new SearchRequest.Builder();
        searchRequestBuilder.index("bank");
        searchRequestBuilder.query(query);
        SearchRequest searchRequest = searchRequestBuilder.build();

        // 打印DSL语句
        log.info("DSL语句: {}", searchRequest.toString());

        // 执行查询
        SearchResponse<Bank> response = client.search(searchRequest, Bank.class);

        // 处理结果
        System.out.println("查询到 " + response.hits().total().value() + " 条记录");
        for (Hit<Bank> hit : response.hits().hits()) {
            System.out.println("ID: " + hit.id() + ", Score: " + hit.score() + ", Source: " + hit.source());
        }
    }

    /**
     * 使用Lambda表达式的Term查询实现
     *
     * @param client Elasticsearch客户端
     * @throws IOException IO异常
     */
    public static void termQueryWithLambda(ElasticsearchClient client) throws IOException {
        System.out.println("=== Term Query 使用 Lambda ===");

        SearchResponse<Bank> response = client.search(s -> s
                        .index("bank")
                        .query(q -> q
                                .term(t -> t
                                        .field("gender")
                                        .value("M")
                                )
                        )
                , Bank.class);

        // 打印DSL语句
        log.info("DSL语句: {}", response.toString());

        // 处理结果
        System.out.println("查询到 " + response.hits().total().value() + " 条记录");
        for (Hit<Bank> hit : response.hits().hits()) {
            System.out.println("ID: " + hit.id() + ", Score: " + hit.score() + ", Source: " + hit.source());
        }
    }

    public static void main(String[] args) throws IOException {
        ElasticsearchClient client = ESConfig.getClient();

        // 执行不使用Lambda的查询
        termQueryWithoutLambda(client);

        System.out.println("----------------------------------------");

        // 执行使用Lambda的查询
        termQueryWithLambda(client);

        client.close();
    }
}