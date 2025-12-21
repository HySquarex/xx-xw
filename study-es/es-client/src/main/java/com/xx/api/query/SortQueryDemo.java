package com.xx.api.query;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.FieldSort;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.SortOptions;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.MatchAllQuery;
import com.xx.config.ESConfig;
import com.xx.entity.Bank;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 排序查询示例
 * 对查询结果进行排序
 * 
 * 示例DSL语句:
 * {
 *   "query": {
 *     "match_all": {}
 *   },
 *   "sort": [
 *     {
 *       "balance": {
 *         "order": "desc"
 *       }
 *     }
 *   ],
 *   "size": 5
 * }
 */
@Slf4j
public class SortQueryDemo {

    /**
     * 不使用Lambda表达式的排序查询实现
     *
     * @param client Elasticsearch客户端
     * @throws IOException IO异常
     */
    public static void sortQueryWithoutLambda(ElasticsearchClient client) throws IOException {
        System.out.println("=== Sort Query 不使用 Lambda ===");

        // 构建MatchAll查询
        MatchAllQuery matchAllQuery = new MatchAllQuery.Builder().build();
        Query query = new Query.Builder().matchAll(matchAllQuery).build();

        // 构建排序选项 (完全不使用Lambda表达式)
        List<SortOptions> sortOptionsList = new ArrayList<>();
        
        // 使用FieldSort构建排序选项
        FieldSort.Builder fieldSortBuilder = new FieldSort.Builder();
        fieldSortBuilder.field("balance");
        fieldSortBuilder.order(SortOrder.Desc);
        FieldSort fieldSort = fieldSortBuilder.build();
        
        SortOptions.Builder sortOptionsBuilder = new SortOptions.Builder();
        sortOptionsBuilder.field(fieldSort);
        SortOptions sortOptions = sortOptionsBuilder.build();
        
        sortOptionsList.add(sortOptions);

        // 构建搜索请求
        SearchRequest.Builder searchRequestBuilder = new SearchRequest.Builder();
        searchRequestBuilder.index("bank");
        searchRequestBuilder.query(query);
        searchRequestBuilder.sort(sortOptionsList);
        searchRequestBuilder.size(5); // 限制返回5条记录
        SearchRequest searchRequest = searchRequestBuilder.build();

        // 打印DSL语句
        log.info("DSL语句: {}", searchRequest.toString());

        // 执行查询
        SearchResponse<Bank> response = client.search(searchRequest, Bank.class);

        // 处理结果
        System.out.println("查询到 " + response.hits().total().value() + " 条记录，按余额降序排列前5:");
        for (Hit<Bank> hit : response.hits().hits()) {
            Bank bank = hit.source();
            System.out.println("ID: " + hit.id() + ", Name: " + bank.getFirstname() + " " + bank.getLastname() +
                    ", Balance: " + bank.getBalance());
        }
    }

    /**
     * 使用Lambda表达式的排序查询实现
     *
     * @param client Elasticsearch客户端
     * @throws IOException IO异常
     */
    public static void sortQueryWithLambda(ElasticsearchClient client) throws IOException {
        System.out.println("=== Sort Query 使用 Lambda ===");

        SearchResponse<Bank> response = client.search(s -> s
                        .index("bank")
                        .query(q -> q
                                .matchAll(m -> m))
                        .sort(so -> so
                                .field(f -> f
                                        .field("balance")
                                        .order(SortOrder.Desc)))
                        .size(5) // 限制返回5条记录
                , Bank.class);

        // 打印DSL语句
        log.info("DSL语句: {}", response.toString());

        // 处理结果
        System.out.println("查询到 " + response.hits().total().value() + " 条记录，按余额降序排列前5:");
        for (Hit<Bank> hit : response.hits().hits()) {
            Bank bank = hit.source();
            System.out.println("ID: " + hit.id() + ", Name: " + bank.getFirstname() + " " + bank.getLastname() +
                    ", Balance: " + bank.getBalance());
        }
    }

    public static void main(String[] args) throws IOException {
        ElasticsearchClient client = ESConfig.getClient();

        // 执行不使用Lambda的查询
        sortQueryWithoutLambda(client);

        System.out.println("----------------------------------------");

        // 执行使用Lambda的查询
        sortQueryWithLambda(client);

        client.close();
    }
}