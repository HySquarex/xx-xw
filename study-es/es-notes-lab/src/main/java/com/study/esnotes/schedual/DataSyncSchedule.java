package com.study.esnotes.schedual;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.bulk.BulkOperation;
import co.elastic.clients.elasticsearch.core.bulk.UpdateOperation;
import co.elastic.clients.elasticsearch.core.search.Hit;
import jakarta.annotation.Resource;
import lombok.CustomLog;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.cglib.core.CollectionUtils;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.core.simple.JdbcClient.MappedQuerySpec;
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

      int pageSize=1000;
      int pageNum=1;
      int offset = pageSize*(pageNum-1);
      String sql = "select * from t where updated_at>= :updatedAt limit :offset , "+pageSize;
      boolean hasNext = false;
      do{
        MappedQuerySpec<Note> query = jdbcClient.sql(sql)
          .param("updatedAt",updatedAt).param("offset",offset)
          .query(Note.class);
        var list = query.list();
        hasNext = list !=null &&  list.size()>0;
        if (hasNext) {
          pageNum++;
          List<NoteIndex> noteIndexs = new ArrayList<>();


          List<BulkOperation> operations = new ArrayList<>();
          list.forEach(note->{
              NoteIndex fromNote = NoteIndex.fromNote(note);
              noteIndexs.add(fromNote);
              BulkOperation operation = BulkOperation.of(bo -> bo.update(o -> o.action(a -> a.docAsUpsert(true).doc(fromNote))));
              operations.add(operation);
          });

            BulkResponse bulkResponse = esClient.bulk(request ->
                    request.index(EsIndexConstant.NOTE_INDEX)
                            .operations(operations));
            boolean errors = bulkResponse.errors();
            if (errors){
                throw new RuntimeException("mysql->es数据同步失败,原因："+bulkResponse.toString());
            }

        }else{
          break;
        }

      }while(hasNext);



    }
}
