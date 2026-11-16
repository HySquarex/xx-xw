package com.study.esnotes.search;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.io.IOException;
import java.util.List;

public interface NoteSearch {
    /**
     * 分页搜索已发布笔记，原文与高亮分别返回。
     *
     * @param input 关键词和分页条件
     * @return 搜索结果与总数关系
     * @throws IOException 搜索请求或响应序列化失败
     */
    SearchPage search(SearchInput input) throws IOException;

    record SearchInput(String keyword, @Min(1) int page, @Min(1) @Max(100) int size) {
    }

    record SearchHit(String noteId, String title, String summary, String authorName,
                     List<String> tags, List<String> titleHighlights, List<String> contentHighlights) {
    }

    record SearchPage(List<SearchHit> items, long total, String totalRelation, int page, int size) {
    }
}
