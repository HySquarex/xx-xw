package com.study.esnotes.maintenance;

import com.study.esnotes.common.ApiException;
import com.study.esnotes.mapper.IndexRebuildMapper;
import com.study.esnotes.pojo.entity.IndexRebuildEntity;
import com.study.esnotes.service.EsPracticeService;
import com.study.esnotes.service.impl.SyncProjectionService;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class IndexMaintenanceService {
    private static final Logger log = LoggerFactory.getLogger(IndexMaintenanceService.class);
    private final IndexRebuildMapper mapper;
    private final EsPracticeService es;
    private final SyncProjectionService projections;
    // shortcut: 闸门只协调本进程的 API 写入和消费者；多实例或外部写入需改成分布式维护协议。
    private final ReentrantReadWriteLock gate = new ReentrantReadWriteLock(true);

    /**
     * 创建索引维护流程。
     *
     * @param mapper 持久化维护状态
     * @param es ES 练习入口
     * @param projections 数据库最新投影
     */
    public IndexMaintenanceService(IndexRebuildMapper mapper, EsPracticeService es, SyncProjectionService projections) {
        this.mapper = mapper;
        this.es = es;
        this.projections = projections;
    }

    /**
     * 获取写请求与任务消费共用的锁。
     *
     * @return 共享锁，必须在 finally 释放
     */
    public Lock contentLock() {
        return gate.readLock();
    }

    /**
     * 查看跨重启保存的维护进度。
     *
     * @return 当前版本和阶段
     */
    public IndexRebuildEntity status() {
        return mapper.selectById(1L);
    }

    /**
     * 拒绝维护期间的内容写入和同步。
     */
    public void requireAvailable() {
        if (!status().getStage().equals("IDLE")) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "正在维护搜索索引，笔记与评论暂时只读", null);
        }
    }

    /**
     * 执行一个维护步骤，ES 抛错时保留原阶段和停写状态。
     *
     * @param action prepare/create/backfill/verify/switch/resume
     * @param version prepare 时使用的新版本前缀
     * @return 成功后的阶段
     * @throws IOException ES 操作失败
     */
    public IndexRebuildEntity execute(String action, String version) throws IOException {
        Lock lock = gate.writeLock();
        lock.lock();
        try {
            IndexRebuildEntity state = status();
            log.info("索引维护开始 action={} version={} stage={}", action, version, state.getStage());
            switch (action) {
                case "prepare" -> {
                    requireStage(state, "IDLE");
                    if (version == null || !version.matches("[a-z][a-z0-9_-]{0,79}")) {
                        throw new ApiException(HttpStatus.BAD_REQUEST, "版本前缀需以小写字母开头，只能包含小写字母、数字、下划线或短横线", null);
                    }
                    state.setTargetVersion(version);
                    state.setStage("PREPARED");
                }
                case "create" -> {
                    requireStage(state, "PREPARED");
                    es.createVersion(state.getTargetVersion());
                    state.setStage("CREATED");
                }
                case "backfill" -> {
                    requireStage(state, "CREATED");
                    long after = 0;
                    List<Long> ids;
                    do {
                        ids = projections.idsAfter(after, 100);
                        if (!ids.isEmpty()) {
                            List<SyncProjectionService.Projection> batch = ids.stream().map(projections::load).toList();
                            es.backfill(state.getTargetVersion(), batch);
                            after = ids.getLast();
                            log.info("重建回填完成一批 version={} count={} after={}", state.getTargetVersion(), ids.size(), after);
                        }
                    } while (!ids.isEmpty());
                    state.setStage("BACKFILLED");
                }
                case "verify" -> {
                    requireStage(state, "BACKFILLED");
                    if (!es.verifyVersion(state.getTargetVersion(), projections.publishedNotes(), projections.publishedComments())) {
                        throw new ApiException(HttpStatus.CONFLICT, "索引核对未通过，继续保持维护状态", null);
                    }
                    state.setStage("VERIFIED");
                }
                case "switch" -> {
                    requireStage(state, "VERIFIED");
                    es.switchVersion(state.getTargetVersion());
                    state.setStage("SWITCHED");
                }
                case "resume" -> {
                    // 恢复只读/消费开关，不执行别名回滚或旧索引删除。
                    state.setStage("IDLE");
                }
                default -> throw new ApiException(HttpStatus.BAD_REQUEST, "未知维护步骤", null);
            }
            state.setUpdatedAt(Instant.now());
            mapper.updateById(state);
            log.info("索引维护完成 action={} version={} stage={}", action, state.getTargetVersion(), state.getStage());
            return state;
        } finally {
            lock.unlock();
        }
    }

    /**
     * 约束维护步骤按顺序执行。
     *
     * @param state 当前状态
     * @param expected 允许的阶段
     */
    private void requireStage(IndexRebuildEntity state, String expected) {
        if (!state.getStage().equals(expected)) {
            throw new ApiException(HttpStatus.CONFLICT, "当前阶段 " + state.getStage() + "，此操作需要 " + expected, null);
        }
    }
}
