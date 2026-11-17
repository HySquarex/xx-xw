package com.study.esnotes.schedual;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.bulk.BulkOperation;
import co.elastic.clients.elasticsearch.core.search.Hit;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.study.esnotes.constant.EsIndexConstant;
import com.study.esnotes.note.Note;
import com.study.esnotes.note.NoteService;
import com.study.esnotes.mapper.AppUserMapper;
import com.study.esnotes.pojo.entity.AppUserEntity;
import com.study.esnotes.pojo.es.NoteDocument;

/**
 * 数据同步定时任务
 */

@Slf4j
@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "app.search.legacy-sync-enabled", havingValue = "true")
public class DataSyncSchedule {
    @Resource
    private ElasticsearchClient esClient;

    @Resource
    private com.study.esnotes.maintenance.IndexMaintenanceService maintenance;

    @Resource
    private NoteService notes;

    @Resource
    private AppUserMapper users;

    /**
     * 分页读取 MySQL 笔记并执行现有的 ES 同步练习。
     *
     * @throws ElasticsearchException ES 请求失败
     * @throws IOException ES 通信失败
     */
    @Scheduled(cron = "0 0 */1 * * ?")
    public void syncTest() throws ElasticsearchException, IOException{
      java.util.concurrent.locks.Lock lock = maintenance.contentLock();
      lock.lock();
      try {
      maintenance.requireAvailable();
      log.info("数据同步任务开始执行");
      SearchResponse<NoteDocument> search = esClient.search(SearchRequest.of(request->request.index(EsIndexConstant.NOTE_INDEX)
                                       .sort(sort->sort.field(field->field.field("updated_at")
                                                              .order(SortOrder.Desc)
                                         )
                                    ).size(1)
                                                                         ), NoteDocument.class);

      List<Hit<NoteDocument>> hits = search.hits().hits();
      LocalDateTime updatedAt = LocalDateTime.now().plusYears(-100);
      if (!hits.isEmpty()) {
          Hit<NoteDocument> hit = hits.get(0);
          NoteDocument source = hit.source();
          if (source != null) {
              updatedAt = source.updatedAt();
          }
      }



      int pageSize=1000;
      int pageNum=1;
      boolean hasNext = false;

      do{
        List<Note> list = notes.updatedSince(updatedAt, pageNum, pageSize);
        hasNext = !list.isEmpty();
        if (hasNext) {
          pageNum++;
          List<NoteDocument> noteIndexs = new ArrayList<>();


          List<BulkOperation> operations = new ArrayList<>();
          list.forEach(note->{
              long authorId = note.authorId();
              AppUserEntity user = users.selectById(authorId);
              String userName = "";
              if (Objects.nonNull(user)) {
                  userName = user.getUsername();
              }
              NoteDocument fromNote = NoteDocument.fromNote(note,userName);
              noteIndexs.add(fromNote);
              BulkOperation operation = BulkOperation.of(bo -> bo.update(o -> o.id(String.valueOf(fromNote.noteId())).action(a -> a.docAsUpsert(true).doc(fromNote))));
              operations.add(operation);
          });

            BulkResponse bulkResponse = esClient.bulk(request ->
                    request.index(EsIndexConstant.NOTE_INDEX)
                            .operations(operations));
            boolean errors = bulkResponse.errors();
            if (errors) {
                throw new RuntimeException("mysql->es数据同步失败,原因："+bulkResponse.toString());
            }

        } else {
          break;
        }

      }while(hasNext);



      } finally {
          lock.unlock();
      }
    }
}
