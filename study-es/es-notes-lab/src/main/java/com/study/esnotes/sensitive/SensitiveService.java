package com.study.esnotes.sensitive;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.github.houbb.sensitive.word.bs.SensitiveWordBs;
import com.github.houbb.sensitive.word.support.result.WordResultHandlers;
import com.study.esnotes.common.ApiException;
import jakarta.annotation.PostConstruct;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class SensitiveService {
    private static final Logger log = LoggerFactory.getLogger(SensitiveService.class);
    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;
    // shortcut: 词库更新只对当前实例生效，部署多个实例时补充版本通知和加载确认。
    private volatile Snapshot snapshot;

    /**
     * 创建词库服务。
     *
     * @param jdbc 数据库客户端
     * @param transactions 事务模板
     */
    public SensitiveService(JdbcClient jdbc, TransactionTemplate transactions) {
        this.jdbc = jdbc;
        this.transactions = transactions;
    }

    /**
     * 完整构建后切换匹配器，失败时保持旧实例。
     *
     * @return 当前加载状态
     */
    @PostConstruct
    public synchronized RuntimeState reload() {
        snapshot = buildSnapshot();
        log.info("词库已加载 count={} loadedAt={}", snapshot.count(), snapshot.loadedAt());
        return runtime();
    }

    /**
     * 获取管理列表。
     *
     * @return 全部词库规则
     */
    public List<Word> list() {
        return jdbc.sql("SELECT id, word, kind, category, enabled FROM sensitive_word ORDER BY id DESC")
                .query(Word.class).list();
    }

    /**
     * 保存规则并在事务成功后切换新匹配器。
     *
     * @param id 编辑规则的 ID，新增时为空
     * @param input 规则内容
     * @return 新加载状态
     */
    public synchronized RuntimeState save(Long id, WordInput input) {
        Snapshot prepared = transactions.execute(status -> {
            if (id == null) {
                jdbc.sql("INSERT INTO sensitive_word(word,kind,category,enabled,updated_at) VALUES(:word,:kind,:category,:enabled,:now)")
                        .param("word", input.word().trim()).param("kind", input.kind()).param("category", input.category())
                        .param("enabled", input.enabled()).param("now", Timestamp.from(Instant.now())).update();
            } else {
                int changed = jdbc.sql("UPDATE sensitive_word SET word=:word,kind=:kind,category=:category,enabled=:enabled,updated_at=:now WHERE id=:id")
                        .param("word", input.word().trim()).param("kind", input.kind()).param("category", input.category())
                        .param("enabled", input.enabled()).param("now", Timestamp.from(Instant.now())).param("id", id).update();
                if (changed == 0) {
                    throw new ApiException(HttpStatus.NOT_FOUND, "词语不存在", null);
                }
            }
            return buildSnapshot();
        });
        snapshot = prepared;
        log.info("词库规则已保存 id={} kind={} count={}", id, input.kind(), snapshot.count());
        return runtime();
    }

    /**
     * 删除规则并切换匹配器。
     *
     * @param id 规则 ID
     * @return 新加载状态
     */
    public synchronized RuntimeState delete(long id) {
        Snapshot prepared = transactions.execute(status -> {
            int changed = jdbc.sql("DELETE FROM sensitive_word WHERE id=:id").param("id", id).update();
            if (changed == 0) {
                throw new ApiException(HttpStatus.NOT_FOUND, "词语不存在", null);
            }
            return buildSnapshot();
        });
        snapshot = prepared;
        log.info("词库规则已删除 id={} count={}", id, snapshot.count());
        return runtime();
    }

    /**
     * 查询当前内存词库状态。
     *
     * @return 加载数量与时间
     */
    public RuntimeState runtime() {
        Snapshot current = snapshot;
        return new RuntimeState(current.count(), current.loadedAt());
    }

    /**
     * 返回原文中的命中位置。
     *
     * @param field 被检查的字段
     * @param text 原始文本
     * @return 命中明细，偏移采用 UTF-16，结束位置不包含在范围内
     */
    public List<Match> check(String field, String text) {
        Snapshot current = snapshot;
        if (current == null) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "词库尚未就绪", null);
        }
        return current.matcher().findAll(text, WordResultHandlers.raw()).stream()
                .map(hit -> new Match(field, hit.word(), hit.startIndex(), hit.endIndex(),
                        text.substring(hit.startIndex(), hit.endIndex()))).toList();
    }

    /**
     * 校验待发布文本。
     *
     * @param field 字段名称
     * @param text 原始文本
     */
    public void requireClean(String field, String text) {
        List<Match> matches = check(field, text);
        if (!matches.isEmpty()) {
            log.info("内容检测未通过 field={} matches={}", field, matches);
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "内容包含需要修改的词语", matches);
        }
    }

    /**
     * 仅从业务规则创建独立匹配器。
     *
     * @return 完整的新实例
     */
    private Snapshot buildSnapshot() {
        List<Word> words = list().stream().filter(Word::enabled).toList();
        var blocked = words.stream().filter(word -> word.kind().equals("BLOCK")).map(Word::word).toList();
        var allowed = words.stream().filter(word -> word.kind().equals("ALLOW")).map(Word::word).toList();
        SensitiveWordBs matcher = SensitiveWordBs.newInstance().wordDeny(() -> blocked).wordAllow(() -> allowed)
                .enableNumCheck(false).enableEmailCheck(false).enableUrlCheck(false).enableIpv4Check(false).init();
        return new Snapshot(matcher, words.size(), Instant.now());
    }

    public record Word(@JsonFormat(shape = JsonFormat.Shape.STRING) long id, String word, String kind,
                       String category, boolean enabled) {
    }

    public record WordInput(@NotBlank @Size(max = 160) String word,
                            @NotNull @Pattern(regexp = "BLOCK|ALLOW") String kind,
                            @NotBlank @Size(max = 64) String category, @NotNull Boolean enabled) {
    }

    public record TextInput(@NotNull String text) {
    }

    public record Match(String field, String word, int start, int end, String original) {
    }

    public record RuntimeState(int count, Instant loadedAt) {
    }

    private record Snapshot(SensitiveWordBs matcher, int count, Instant loadedAt) {
    }
}
