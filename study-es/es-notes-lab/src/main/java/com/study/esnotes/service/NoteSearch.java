package com.study.esnotes.service;

import com.study.esnotes.common.ApiException;
import com.study.esnotes.pojo.es.NoteDocument;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

public interface NoteSearch {
    /**
     * 创建索引及读写别名。
     *
     * @throws IOException ES 通信失败
     */
    void initializeIndex() throws IOException;

    /**
     * 写入笔记索引。
     *
     * @param document 数据库最新状态
     * @throws IOException ES 通信失败
     */
    void upsert(NoteDocument document) throws IOException;

    /**
     * 幂等删除笔记索引文档。
     *
     * @param noteId 笔记 ID
     * @throws IOException ES 通信失败
     */
    void delete(String noteId) throws IOException;

    /**
     * 搜索公开笔记。
     *
     * @param input 搜索条件
     * @return 分页结果
     * @throws IOException ES 通信失败
     */
    SearchPage search(SearchInput input) throws IOException;

    record SearchInput(String keyword, @Min(1) int page, @Min(1) @Max(100) int size,
                       String category, List<@NotBlank String> tags,
                       LocalDateTime publishedFrom, LocalDateTime publishedTo,
                       @Pattern(regexp = "relevance|newest|comments|hot") String sort, boolean facets) {
        /**
         * 统一可选搜索条件，时间按 UTC 解释，范围包含两端。
         *
         * @param keyword 关键词
         * @param page 从 1 开始的页码
         * @param size 每页数量
         * @param category 精确分类，可空
         * @param tags 必须全部满足的标签，可空
         * @param publishedFrom 发布时间下界，可空
         * @param publishedTo 发布时间上界，可空
         * @param sort 排序方式，默认相关度
         * @param facets 是否请求分类和标签计数
         */
        public SearchInput {
            keyword = keyword == null ? "" : keyword.trim();
            category = category == null ? "" : category.trim();
            tags = tags == null ? List.of() : tags.stream().toList();
            sort = sort == null ? "relevance" : sort;
            if (publishedFrom != null && publishedTo != null && publishedFrom.isAfter(publishedTo)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "开始时间不能晚于结束时间", null);
            }
        }

        /**
         * 保留原关键词搜索调用方式。
         *
         * @param keyword 关键词
         * @param page 页码
         * @param size 每页数量
         */
        public SearchInput(String keyword, int page, int size) {
            this(keyword, page, size, null, null, null, null, null, false);
        }

        /**
         * 判断是否需要新增的 ES 筛选、排序或聚合练习。
         *
         * @return 是否需要进阶实现
         */
        public boolean advanced() {
            return !category.isBlank() || !tags.isEmpty() || publishedFrom != null || publishedTo != null
                    || !sort.equals("relevance") || facets;
        }
    }

    record SearchHit(String noteId, String title, String summary, String authorName,
                     List<String> tags, List<String> titleHighlights, List<String> contentHighlights) {
    }

    record Bucket(String key, long count) {
    }

    record Facets(List<Bucket> categories, List<Bucket> tags) {
    }

    record SearchPage(List<SearchHit> items, long total, String totalRelation, int page, int size, Facets facets) {
        /**
         * 保留原搜索结果的构造方式，未请求聚合时不提供计数。
         *
         * @param items 当前页
         * @param total 总命中数
         * @param totalRelation eq 或 gte
         * @param page 页码
         * @param size 请求页大小
         */
        public SearchPage(List<SearchHit> items, long total, String totalRelation, int page, int size) {
            this(items, total, totalRelation, page, size, null);
        }
    }
}
