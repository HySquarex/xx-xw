package com.study.esnotes.schedual;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import jakarta.annotation.Resource;
import lombok.CustomLog;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.core.simple.JdbcClient.ResultQuerySpec;
import org.springframework.jdbc.core.simple.JdbcClient.ResultQuerySpec;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.annotation.Schedules;
import org.springframework.stereotype.Component;

import com.study.esnotes.constant.EsIndexConstant;
import com.study.esnotes.note.Note;
import com.study.esnotes.pojo.es.NoteIndex;

/**
 * 数据同步定时任务
 */

@Slf4j
@Component
public class DataSyncSchedule {
    @Resource
    private ElasticsearchClient esClient;

    @Resource
    private JdbcClient jdbcClient;

    @Scheduled(cron = "*/5 * * * * ?")
    public void syncTest() throws ElasticsearchException, IOException{
      log.info("数据同步任务开始执行");
      SearchResponse<NoteIndex> search = esClient.search(SearchRequest.of(request->request.index(EsIndexConstant.NOTE_INDEX)
                                       .sort(sort->sort.field(field->field.field("updated_at")
                                                              .order(SortOrder.Desc)
                                         )
                                    ).size(1)
                                                                         ),NoteIndex.class);

      List<Hit<NoteIndex>> hits = search.hits().hits();
      Hit<NoteIndex> hit = hits.get(0);
      NoteIndex source = hit.source();
      LocalDateTime updatedAt = source.updatedAt();

      jdbcClient.sql("select * from t where updated_at>= :updatedAt")
        .param("updatedAt",updatedAt)
        .query(Note.class);
    }
}
