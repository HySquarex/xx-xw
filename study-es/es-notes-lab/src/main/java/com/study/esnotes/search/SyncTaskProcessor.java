package com.study.esnotes.search;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.study.esnotes.common.ApiException;
import com.study.esnotes.maintenance.IndexMaintenanceService;
import com.study.esnotes.mapper.SearchSyncTaskMapper;
import com.study.esnotes.pojo.entity.SearchSyncTaskEntity;
import java.util.List;
import java.util.concurrent.locks.Lock;

import com.study.esnotes.service.EsPracticeService;
import com.study.esnotes.service.impl.SyncProjectionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class SyncTaskProcessor {
    private static final Logger log = LoggerFactory.getLogger(SyncTaskProcessor.class);
    private final SearchSyncTaskMapper mapper;
    private final SyncProjectionService projections;
    private final EsPracticeService es;
    private final IndexMaintenanceService maintenance;

    /**
     * 创建单实例串行任务消费者。
     *
     * @param mapper 持久化任务
     * @param projections 数据库投影
     * @param es ES 练习入口
     * @param maintenance 维护闸门
     */
    public SyncTaskProcessor(SearchSyncTaskMapper mapper, SyncProjectionService projections,
                             EsPracticeService es, IndexMaintenanceService maintenance) {
        this.mapper = mapper;
        this.projections = projections;
        this.es = es;
        this.maintenance = maintenance;
    }

    /**
     * 串行消费一批待处理任务，失败保留原因；崩溃后 PENDING 可安全重放。
     *
     * @param size 最大处理数量
     * @return 本次成功和失败数量
     */
    public synchronized RunResult process(int size) {
        Lock lock = maintenance.contentLock();
        lock.lock();
        try {
            maintenance.requireAvailable();
            List<SearchSyncTaskEntity> tasks = mapper.selectList(Wrappers.<SearchSyncTaskEntity>lambdaQuery()
                    .eq(SearchSyncTaskEntity::getStatus, "PENDING").orderByAsc(SearchSyncTaskEntity::getId)
                    .last("LIMIT " + size));
            int succeeded = 0;
            int failed = 0;
            for (SearchSyncTaskEntity task : tasks) {
                log.info("同步任务开始 id={} noteId={} attempt={}", task.getId(), task.getNoteId(), task.getAttempts() + 1);
                task.setAttempts(task.getAttempts() + 1);
                try {
                    es.synchronize(projections.load(task.getNoteId()));
                    task.setStatus("SUCCESS");
                    task.setLastError(null);
                    succeeded++;
                } catch (Exception exception) {
                    task.setStatus("FAILED");
                    task.setLastError(exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage());
                    failed++;
                    log.warn("同步任务失败 id={} reason={}", task.getId(), task.getLastError());
                }
                mapper.update(Wrappers.<SearchSyncTaskEntity>lambdaUpdate().eq(SearchSyncTaskEntity::getId, task.getId())
                        .set(SearchSyncTaskEntity::getAttempts, task.getAttempts()).set(SearchSyncTaskEntity::getStatus, task.getStatus())
                        .set(SearchSyncTaskEntity::getLastError, task.getLastError()));
                log.info("同步任务完成 id={} status={}", task.getId(), task.getStatus());
            }
            return new RunResult(succeeded, failed);
        } finally {
            lock.unlock();
        }
    }

    /**
     * 将失败任务重新排入队列，和消费者互斥以免覆盖处理结果。
     *
     * @param id 任务 ID
     */
    public synchronized void retry(long id) {
        int updated = mapper.update(Wrappers.<SearchSyncTaskEntity>lambdaUpdate()
                .eq(SearchSyncTaskEntity::getId, id).eq(SearchSyncTaskEntity::getStatus, "FAILED")
                .set(SearchSyncTaskEntity::getStatus, "PENDING").set(SearchSyncTaskEntity::getLastError, null));
        if (updated == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "只能重试已失败的任务", null);
        }
        log.info("同步任务已重新入队 id={}", id);
    }

    public record RunResult(int succeeded, int failed) {
    }
}
