package com.study.esnotes.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** 搜索扩展接口与 ES 练习共用的数据契约。 */
public final class SearchFeatures {
    /**
     * 禁止实例化数据契约容器。
     */
    private SearchFeatures() {
    }

    public record CommentHit(String commentId, String rootId, String replyToCommentId,
                             String authorName, String content, List<String> highlights, Instant createdAt) {
    }

    public record CommentPage(List<CommentHit> items, long total, String totalRelation, int page, int size) {
    }

    public record SearchEvent(String eventId, String keyword, Instant searchedAt, long total, String totalRelation) {
    }

    public record TrendingTerm(String keyword, long searches) {
    }

    public record DailyCount(LocalDate day, long searches, long zeroResults) {
    }

    public record Statistics(Instant from, Instant to, String timezone, long searches, long zeroResults,
                             double zeroResultRate, List<DailyCount> days, List<TrendingTerm> noResultKeywords) {
    }

    public record CursorInput(@NotNull @Valid NoteSearch.SearchInput query, String cursor) {
    }

    public record CursorPage(List<NoteSearch.SearchHit> items, String nextCursor, boolean hasMore, NoteSearch.Facets facets) {
    }

    // PIT 和排序值只在服务端保存，不信任客户端提交的 ES 状态。
    public record CursorBatch(List<NoteSearch.SearchHit> items, String pitId, List<Object> after, boolean hasMore,
                              long total, String totalRelation, NoteSearch.Facets facets) {
    }
}
