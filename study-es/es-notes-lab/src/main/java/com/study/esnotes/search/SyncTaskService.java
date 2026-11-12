package com.study.esnotes.search;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class SyncTaskService {
    private final JdbcClient jdbc;

    /**
     * 创建同步任务服务。
     *
     * @param jdbc 数据库客户端
     */
    public SyncTaskService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 在调用方业务事务中保存待同步任务。
     *
     * @param noteId 笔记 ID
     */
    public void enqueue(long noteId) {
        jdbc.sql("INSERT INTO search_sync_task(note_id,status,created_at) VALUES(:id,'PENDING',:now)")
                .param("id", noteId).param("now", Timestamp.from(Instant.now())).update();
    }

    /**
     * 查看最近的任务，供 ES 接入验收使用。
     *
     * @return 最近一百条任务
     */
    public List<Map<String, Object>> recent() {
        return jdbc.sql("SELECT id,note_id,status,attempts,last_error,created_at FROM search_sync_task ORDER BY id DESC LIMIT 100")
                .query().listOfRows();
    }
}
