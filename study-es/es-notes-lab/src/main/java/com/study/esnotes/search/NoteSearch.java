package com.study.esnotes.search;

import co.elastic.clients.elasticsearch.core.DeleteRequest;
import co.elastic.clients.elasticsearch.core.UpdateRequest;
import co.elastic.clients.util.ObjectBuilder;
import com.study.esnotes.common.ApiException;
import com.study.esnotes.constant.EsIndexConstant;
import com.study.esnotes.pojo.es.NoteDocument;
import com.study.esnotes.util.EsUtils;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.util.List;
import java.util.function.Function;

public interface NoteSearch {
    /**
     * 创建索引及读写别名，由学习者完成 ES-01。
     *
     * @throws ApiException 练习尚未实现
     */
     void initializeIndex() throws IOException;

    /**
     * 写入已发布笔记，由学习者完成 ES-02。
     *
     * @param document 从数据库最新状态构建的搜索文档
     * @throws ApiException 练习尚未实现
     */
     void upsert(NoteDocument document) throws IOException ;

    /**
     * 幂等删除笔记搜索文档，由学习者完成 ES-02。
     *
     * @param noteId 笔记 ID
     * @throws ApiException 练习尚未实现
     */
    void delete(String noteId) throws IOException;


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
