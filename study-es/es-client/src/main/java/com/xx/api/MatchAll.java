package com.xx.api;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.MatchAllQuery;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.xx.config.ESConfig;
import com.xx.entity.Bank;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.List;

/**
 * match_all 查询所有
 * get /bank/_search
 * {
 *     "query":{
 *         "match_all":{}
 *     }
 * }
 *
 */
public class MatchAll {
    public static void main(String[] args) throws IOException {
        ElasticsearchClient client = ESConfig.getClient();
        MatchAllQuery matchAllQuery = new MatchAllQuery.Builder().build();

        SearchRequest searchRequest = new SearchRequest.Builder()
                .index("bank")
                .query(matchAllQuery).build();
        SearchResponse<Bank> response = client.search(searchRequest, Bank.class);
        for (Hit<Bank> hit : response.hits().hits()) {
            System.out.println("ID: " + hit.id());
            System.out.println("Score: " + hit.score());
            System.out.println("User: " + hit.source());
            System.out.println("====================================");
        }
        client.close();
    }
}
