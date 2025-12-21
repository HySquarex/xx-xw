package com.xx.api.query;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.MatchQuery;
import com.xx.config.ESConfig;
import com.xx.entity.Bank;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

/**
 * Match查询示例
 * 全文搜索，会对输入的文本进行分析
 * 
 * 示例DSL语句:
 * {
 *   "query": {
 *     "match": {
 *       "employer": "Pyrami"
 *     }
 *   }
 * }
 */
@Slf4j
public class MatchQueryDemo {

    /**
     * 不使用Lambda表达式的Match查询实现
     *
     * @param client Elasticsearch客户端
     * @throws IOException IO异常
     */
    public static void matchQueryWithoutLambda(ElasticsearchClient client) throws IOException {
        System.out.println("=== Match Query 不使用 Lambda ===");

        // 构建Match查询 (完全不使用Lambda表达式)
        MatchQuery.Builder matchQueryBuilder = new MatchQuery.Builder();
        matchQueryBuilder.field("employer");
        matchQueryBuilder.query("Pyrami");
        MatchQuery matchQuery = matchQueryBuilder.build();

        Query.Builder queryBuilder = new Query.Builder();
        queryBuilder.match(matchQuery);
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
            System.out.println("ID: " + hit.id() + ", Score: " + hit.score() + ", Employer: " + hit.source().getEmployer());
        }
    }

    /**
     * 使用Lambda表达式的Match查询实现
     *
     * @param client Elasticsearch客户端
     * @throws IOException IO异常
     */
    public static void matchQueryWithLambda(ElasticsearchClient client) throws IOException {
        System.out.println("=== Match Query 使用 Lambda ===");

        SearchResponse<Bank> response = client.search(s -> s
                        .index("bank")
                        .query(q -> q
                                .match(m -> m
                                        .field("employer")
                                        .query("Pyrami")
                                )
                        )
                , Bank.class);

        // 打印DSL语句
        log.info("DSL语句: {}", response.toString());

        // 处理结果
        System.out.println("查询到 " + response.hits().total().value() + " 条记录");
        for (Hit<Bank> hit : response.hits().hits()) {
            System.out.println("ID: " + hit.id() + ", Score: " + hit.score() + ", Employer: " + hit.source().getEmployer());
        }
    }

    public static void main(String[] args) throws IOException {
        ElasticsearchClient client = ESConfig.getClient();

        // 执行不使用Lambda的查询
        matchQueryWithoutLambda(client);

        System.out.println("----------------------------------------");

        // 执行使用Lambda的查询
        matchQueryWithLambda(client);

        client.close();
    }
}