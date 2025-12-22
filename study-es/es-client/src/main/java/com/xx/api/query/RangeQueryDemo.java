package com.xx.api.query;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.NumberRangeQuery;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.RangeQuery;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import com.xx.config.ESConfig;
import com.xx.entity.Bank;
import lombok.extern.slf4j.Slf4j;
import jakarta.json.stream.JsonGenerator;

import java.io.IOException;
import java.io.ByteArrayOutputStream;

/**
 * Range范围查询示例
 * 查询某个字段在指定范围内的文档
 * 
 * 示例DSL语句:
 * {
 *   "query": {
 *     "range": {
 *       "age": {
 *         "gte": 20,
 *         "lte": 40
 *       }
 *     }
 *   }
 * }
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

        // 构建Range查询 (完全不使用Lambda表达式)
        RangeQuery.Builder rangeQueryBuilder = new RangeQuery.Builder();
        NumberRangeQuery.Builder numberRangeQuery = new NumberRangeQuery.Builder().field("age").gte(20d).lte(40d);
        rangeQueryBuilder.number(numberRangeQuery.build());

        RangeQuery rangeQuery = rangeQueryBuilder.build();

        Query.Builder queryBuilder = new Query.Builder();
        queryBuilder.range(rangeQuery);
        Query query = queryBuilder.build();

        // 构建搜索请求
        SearchRequest.Builder searchRequestBuilder = new SearchRequest.Builder();
        searchRequestBuilder.index("bank");
        searchRequestBuilder.query(query);
        SearchRequest searchRequest = searchRequestBuilder.build();

        // 打印DSL语句
        log.info("DSL语句: {}", printDSL(searchRequest));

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

        SearchRequest searchRequest = SearchRequest.of(s -> s
                        .index("bank")
                        .query(q -> q
                                .range(r -> r
                                        .term(t -> t
                                                .field("age")
                                                .gte("20")
                                                .lte("40"))

                                )
                        ));

        // 打印DSL语句
        log.info("DSL语句: {}", printDSL(searchRequest));

        SearchResponse<Bank> response = client.search(searchRequest, Bank.class);

        // 处理结果
        System.out.println("查询到 " + response.hits().total().value() + " 条记录");
        for (Hit<Bank> hit : response.hits().hits()) {
            System.out.println("ID: " + hit.id() + ", Age: " + hit.source().getAge() + ", Name: " + 
                               hit.source().getFirstname() + " " + hit.source().getLastname());
        }
    }
    
    /**
     * 将SearchRequest对象转换为DSL字符串
     * 
     * @param searchRequest 搜索请求对象
     * @return DSL字符串
     */
    private static String printDSL(SearchRequest searchRequest) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            JacksonJsonpMapper mapper = new JacksonJsonpMapper();
            JsonGenerator generator = mapper.jsonProvider().createGenerator(baos);
            mapper.serialize(searchRequest, generator);
            generator.close();
            return baos.toString();
        } catch (Exception e) {
            log.error("DSL语句打印异常: {}", e.getMessage(), e);
            return "Error generating DSL";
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