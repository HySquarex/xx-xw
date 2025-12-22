package com.xx.api.index;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.cat.IndicesResponse;
import co.elastic.clients.elasticsearch.cat.indices.IndicesRecord;
import com.xx.config.ESConfig;

import java.io.IOException;

/**
 * 获取所有索引
 * 相当于执行 GET /_cat/indices
 * 
 * 示例响应格式:
 * health status index uuid pri rep docs.count docs.deleted store.size pri.store.size
 * green open bank xxxx 1 1 1000 0 512kb 256kb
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