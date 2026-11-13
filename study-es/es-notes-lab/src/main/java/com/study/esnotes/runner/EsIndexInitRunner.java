package com.study.esnotes.runner;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import co.elastic.clients.elasticsearch.indices.CreateIndexRequest;
import co.elastic.clients.elasticsearch.indices.CreateIndexResponse;
import co.elastic.clients.elasticsearch.indices.ElasticsearchIndicesClient;
import co.elastic.clients.elasticsearch.indices.ExistsRequest;
import co.elastic.clients.transport.endpoints.BooleanResponse;
import com.study.esnotes.config.EsClientConfig;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
public class EsIndexInitRunner implements ApplicationRunner {
    @Resource
    private ElasticsearchClient esClient;

    private final String NOTE_INDEX = "note_index";

    private final String NOTE_INDEX_MAPPING= """
                {
                    "mappings": {
                      "properties": {
                        "author_id": {
                          "type": "integer"
                        },
                        "author_name": {
                          "type": "text"
                        },
                        "category": {
                          "type": "keyword"
                        },
                        "comment_count": {
                          "type": "integer"
                        },
                        "content": {
                          "type": "text"
                        },
                        "cover_url": {
                          "type": "keyword"
                        },
                        "note_id": {
                          "type": "integer"
                        },
                        "published_at": {
                          "type": "date",
                          "format": "yyyy-MM-dd HH:mm:ss"
                        },
                        "status": {
                          "type": "keyword"
                        },
                        "tags": {
                          "type": "keyword"
                        },
                        "title": {
                          "type": "text"
                        },
                        "updated_at": {
                          "type": "date",
                          "format": "yyyy-MM-dd HH:mm:ss"
                        }
                      }
                    }
                  }
            """;

    @Override
    public void run(ApplicationArguments args) throws Exception {
      log.info("索引初始化开始。。。");
      BooleanResponse existsResp = esClient.indices().exists(
                ExistsRequest.of(request -> request.index(NOTE_INDEX)));
      if (existsResp.value()){
          log.info("{}索引已存在",NOTE_INDEX);
      }else{
          log.info("{}索引不存在，准备创建",NOTE_INDEX);
          CreateIndexResponse createRep = esClient.indices().create(CreateIndexRequest.of(
                          request -> request.index(NOTE_INDEX)
                                  .mappings(
                                          m -> m.properties("note_id", p -> p.integer(i -> i))
                                                  .properties("author_id", p -> p.integer(i -> i))
                                                  .properties("author_name", p -> p.text(t -> t))
                                                  .properties("title", p -> p.text(t -> t))
                                                  .properties("content", p -> p.text(t -> t))
                                                  .properties("category", p -> p.keyword(k -> k))
                                                  .properties("tags", p -> p.keyword(k -> k))
                                                  .properties("cover_url", p -> p.keyword(k -> k))
                                                  .properties("status", p -> p.keyword(k -> k))
                                                  .properties("comment_count", p -> p.integer(k -> k))
                                                  .properties("published_at", p -> p.date(k -> k.format("yyyy-MM-dd HH:mm:ss")))
                                                  .properties("updated_at", p -> p.date(k -> k.format("yyyy-MM-dd HH:mm:ss")))
                                  )
                                  .settings(s -> s.numberOfShards("1").numberOfReplicas("0"))
                  )
          );
          boolean acknowledged = createRep.acknowledged();
          if (acknowledged){
              log.info("{} 索引创建成功",NOTE_INDEX);
          }

          // 这些写方便一些，可以根据json字符串直接创建
          /*try (InputStream inputStream = new ByteArrayInputStream(NOTE_INDEX_MAPPING.getBytes(StandardCharsets.UTF_8))){
              CreateIndexResponse createResp = esClient.indices().create(CreateIndexRequest.of(
                              request -> request.index(NOTE_INDEX).withJson(inputStream)
                      )
              );
              boolean acknowledged = createRep.acknowledged();
              if (acknowledged){
                  log.info("{} 索引创建成功",NOTE_INDEX);
              }
          }*/





      }

    }
}
