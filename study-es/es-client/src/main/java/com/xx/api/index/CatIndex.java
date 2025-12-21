package com.xx.api.index;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.cat.IndicesResponse;
import co.elastic.clients.elasticsearch.cat.indices.IndicesRecord;
import com.xx.config.ESConfig;

import java.io.IOException;

/**
 * 获取所有索引
 * get /_cat/indices
 */
public class CatIndex {
    public static void main(String[] args) throws IOException {
        ElasticsearchClient client = ESConfig.getClient();
        IndicesResponse indices = client.cat().indices();
        for (IndicesRecord index : indices.valueBody()) {
            System.out.println(index.index());
        }
        client.close();
    }
}
