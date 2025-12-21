package com.xx.api.query;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.xx.config.ESConfig;

public class MatchQuery {
    public static void main(String[] args) {
        ElasticsearchClient client = ESConfig.getClient();

    }
}
