package com.study.esnotes.service.impl;

import com.study.esnotes.auth.CurrentUser;
import com.study.esnotes.common.ApiException;
import com.study.esnotes.note.Note;
import com.study.esnotes.note.NoteService;
import com.study.esnotes.sensitive.SensitiveService;
import com.study.esnotes.service.SearchFeatures.*;
import java.io.IOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import com.study.esnotes.service.EsPracticeService;
import com.study.esnotes.service.NoteSearch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class SearchFeatureService {
    private static final Logger log = LoggerFactory.getLogger(SearchFeatureService.class);
    private final EsPracticeService es;
    private final NoteService notes;
    private final SensitiveService sensitive;

    /**
     * 创建扩展搜索的业务编排。
     *
     * @param es ES 练习入口
     * @param notes 笔记权限服务
     * @param sensitive 敏感词检查
     */
    public SearchFeatureService(EsPracticeService es, NoteService notes, SensitiveService sensitive) {
        this.es = es;
        this.notes = notes;
        this.sensitive = sensitive;
    }

    /**
     * 记录成功的非空关键词搜索，事件写入失败不改变搜索结果。
     *
     * @param input 已执行的搜索条件
     * @param total 命中数
     * @param relation eq 或 gte
     */
    public void record(NoteSearch.SearchInput input, long total, String relation) {
        if (input.keyword().isBlank()) {
            return;
        }
        SearchEvent event = new SearchEvent(UUID.randomUUID().toString(), input.keyword(), Instant.now(), total, relation);
        try {
            es.recordEvent(event);
            log.info("搜索事件记录成功 id={} keyword={}", event.eventId(), event.keyword());
        } catch (Exception exception) {
            log.warn("搜索成功但事件记录失败 id={} reason={}", event.eventId(), exception.getMessage());
        }
    }

    /**
     * 先检查参照笔记的可见性，再查相关推荐。
     *
     * @param id 笔记 ID
     * @param actor 当前用户，可空
     * @param size 候选数量
     * @return 相关推荐
     * @throws IOException ES 通信失败
     */
    public List<NoteSearch.SearchHit> related(long id, CurrentUser actor, int size) throws IOException {
        Note note = notes.visible(id, actor);
        return es.related(note, size);
    }

    /**
     * 查询输入建议，空输入直接清空。
     *
     * @param prefix 输入内容
     * @return 去重标题
     * @throws IOException ES 通信失败
     */
    public List<String> suggestions(String prefix) throws IOException {
        if (prefix.isBlank()) {
            return List.of();
        }
        return es.suggestions(prefix.trim());
    }

    /**
     * 检查笔记公开可见后搜索评论。
     *
     * @param noteId 笔记 ID
     * @param keyword 非空关键词
     * @param page 页码
     * @param size 每页数量
     * @return 评论搜索分页
     * @throws IOException ES 通信失败
     */
    public CommentPage comments(long noteId, String keyword, int page, int size) throws IOException {
        notes.visible(noteId, null);
        return es.comments(noteId, keyword.trim(), page, size);
    }

    /**
     * 返回最近 24 小时热词，公开前应用当前敏感词规则。
     *
     * @return 实际事件统计的安全热词
     * @throws IOException ES 通信失败
     */
    public List<TrendingTerm> trending() throws IOException {
        Instant to = Instant.now();
        return es.trending(to.minus(1, ChronoUnit.DAYS), to).stream()
                .filter(term -> sensitive.check("keyword", term.keyword()).isEmpty()).limit(10).toList();
    }

    /**
     * 返回管理员指定时间窗口内的统计，窗口采用左闭右开。
     *
     * @param from UTC 起点
     * @param to UTC 终点
     * @return 按 UTC 日期统计的搜索数据
     * @throws IOException ES 通信失败
     */
    public Statistics statistics(Instant from, Instant to) throws IOException {
        if (!from.isBefore(to)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "统计起点必须早于终点", null);
        }
        return es.statistics(from, to);
    }
}
