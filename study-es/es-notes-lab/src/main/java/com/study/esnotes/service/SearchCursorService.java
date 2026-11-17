package com.study.esnotes.service;

import com.study.esnotes.common.ApiException;
import com.study.esnotes.service.SearchFeatures.*;
import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.study.esnotes.service.impl.SearchFeatureService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class SearchCursorService {
    private static final Logger log = LoggerFactory.getLogger(SearchCursorService.class);
    private final EsPracticeService es;
    private final SearchFeatureService features;
    // shortcut: 单实例内存游标，重启后客户端重新搜索；多实例时再共享游标状态。
    private final Map<String, Session> sessions = new HashMap<>();

    /**
     * 创建服务端游标管理器。
     *
     * @param es PIT 练习入口
     * @param features 搜索事件服务
     */
    public SearchCursorService(EsPracticeService es, SearchFeatureService features) {
        this.es = es;
        this.features = features;
    }

    /**
     * 创建或消费一次游标，查询条件必须与首批完全一致。
     *
     * @param input 搜索条件和不透明游标
     * @return 当前批与下一次游标
     * @throws IOException ES 通信失败
     */
    public synchronized CursorPage search(CursorInput input) throws IOException {
        NoteSearch.SearchInput query = input.query();
        if (query.page() != 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "连续浏览的 page 固定为 1", null);
        }
        boolean first = input.cursor() == null || input.cursor().isBlank();
        String token = first ? UUID.randomUUID().toString() : input.cursor();
        Session session = sessions.get(token);
        if (!first && (session == null || session.expiresAt().isBefore(Instant.now()))) {
            throw new ApiException(HttpStatus.GONE, "搜索快照已过期，请重新搜索", null);
        }
        if (first) {
            session = new Session(query, es.openPit(), List.of(), Instant.now().plusSeconds(120));
            sessions.put(token, session);
        } else if (!session.query().equals(query)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "游标不能用于另一组搜索条件", null);
        }
        CursorBatch batch;
        try {
            batch = es.cursor(query, session.pitId(), session.after());
        } catch (IOException | RuntimeException exception) {
            if (first) {
                try {
                    close(token);
                } catch (Exception closeError) {
                    log.warn("失败搜索的 PIT 待过期清理 reason={}", closeError.getMessage());
                }
            }
            throw exception;
        }
        sessions.remove(token);
        String next = UUID.randomUUID().toString();
        sessions.put(next, new Session(query, batch.pitId(), batch.after(), Instant.now().plusSeconds(120)));
        if (!batch.hasMore()) {
            try {
                close(next);
            } catch (Exception exception) {
                log.warn("末页 PIT 待过期清理 reason={}", exception.getMessage());
            }
            next = null;
        }
        if (first) {
            features.record(query, batch.total(), batch.totalRelation());
        }
        return new CursorPage(batch.items(), next, batch.hasMore(), batch.facets());
    }

    /**
     * 主动关闭当前游标，已经释放的游标幂等成功。
     *
     * @param token 客户端游标
     * @throws IOException ES 通信失败
     */
    public synchronized void close(String token) throws IOException {
        Session session = sessions.get(token);
        if (session != null) {
            es.closePit(session.pitId());
            sessions.remove(token);
            log.info("搜索快照已关闭 cursor={}", token);
        }
    }

    /**
     * 清理无人继续使用的游标，ES 端还需由 keep_alive 自动过期。
     */
    @Scheduled(fixedDelay = 30000)
    public synchronized void expire() {
        for (String token : List.copyOf(sessions.keySet())) {
            Session session = sessions.get(token);
            if (session.expiresAt().isBefore(Instant.now())) {
                try {
                    close(token);
                } catch (Exception exception) {
                    sessions.remove(token);
                    log.warn("过期快照关闭失败，等待 ES keep_alive 到期 reason={}", exception.getMessage());
                }
            }
        }
    }

    private record Session(NoteSearch.SearchInput query, String pitId, List<Object> after, Instant expiresAt) {
    }
}
