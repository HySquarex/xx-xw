package com.study.esnotes.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.study.esnotes.mapper.SearchSyncTaskMapper;
import com.study.esnotes.pojo.entity.SearchSyncTaskEntity;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class SyncTaskService {
    private final SearchSyncTaskMapper mapper;

    /**
     * 创建同步任务服务。
     *
     * @param mapper 同步任务数据访问
     */
    public SyncTaskService(SearchSyncTaskMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 在调用方业务事务中保存待同步任务。
     *
     * @param noteId 笔记 ID
     */
    public void enqueue(long noteId) {
        SearchSyncTaskEntity entity = new SearchSyncTaskEntity();
        entity.setNoteId(noteId);
        entity.setStatus("PENDING");
        entity.setAttempts(0);
        entity.setCreatedAt(Instant.now());
        mapper.insert(entity);
    }

    /**
     * 查看最近的任务，供 ES 接入验收使用。
     *
     * @return 最近一百条任务，保留接口约定的下划线字段名
     */
    public List<Map<String, Object>> recent() {
        return mapper.selectMaps(Wrappers.<SearchSyncTaskEntity>query()
                .select("id", "note_id", "status", "attempts", "last_error", "created_at")
                .orderByDesc("id").last("LIMIT 100"));
    }
}
