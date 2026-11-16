package com.study.esnotes.search;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.*;
import co.elastic.clients.elasticsearch.core.search.HighlightField;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch.core.search.HitsMetadata;
import co.elastic.clients.json.JsonData;
import co.elastic.clients.util.ObjectBuilder;
import com.study.esnotes.common.ApiException;
import com.study.esnotes.constant.EsIndexConstant;
import com.study.esnotes.pojo.es.NoteDocument;
import com.study.esnotes.util.EsUtils;
import jakarta.annotation.Resource;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class NoteSearchService {

    @Resource
    private ElasticsearchClient esClient;
    /**
     * 创建索引及读写别名，由学习者完成 ES-01。
     *
     * @throws ApiException 练习尚未实现
     */
    public void initializeIndex() throws IOException {
        //  ES-01：配置官方客户端，设计并创建 mapping 和别名。
        EsUtils.createIndex(EsIndexConstant.NOTE_INDEX,EsIndexConstant.NOTE_INDEX_MAPPING);
    }

    /**
     * 写入已发布笔记，由学习者完成 ES-02。
     *
     * @param document 从数据库最新状态构建的搜索文档
     * @throws ApiException 练习尚未实现
     */
    public void upsert(NoteDocument document) throws IOException {
        // ES-02：使用稳定文档 ID 写入，记录 JSON 请求与 ES 响应。
        esClient.update(UpdateRequest.of(
                (Function<UpdateRequest.Builder<NoteDocument, NoteDocument>, ObjectBuilder<UpdateRequest<NoteDocument, NoteDocument>>>) tDocumentTPartialDocumentBuilder ->
                        tDocumentTPartialDocumentBuilder
                                .index(EsIndexConstant.NOTE_INDEX)
                                .doc(document).id(String.valueOf(document.noteId()))
                                .docAsUpsert(true))
                , NoteDocument.class);
        throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "笔记索引写入尚未完成", null);
    }

    /**
     * 幂等删除笔记搜索文档，由学习者完成 ES-02。
     *
     * @param noteId 笔记 ID
     * @throws ApiException 练习尚未实现
     */
    public void delete(String noteId) throws IOException {
        //  ES-02：删除指定文档，不存在时按成功处理。
        esClient.delete(DeleteRequest.of(req -> req.id(noteId).index(EsIndexConstant.NOTE_INDEX)));
        throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "笔记索引删除尚未完成", null);
    }

    /**
     * 搜索公开笔记，由学习者完成 ES-03。
     *
     * @param input 关键词和分页条件
     * @return 搜索结果，原文与高亮分开
     * @throws ApiException 练习尚未实现
     */
    public SearchPage search(SearchInput input) throws IOException {
        // TODO ES-03：实现全文查询、公开状态过滤、排序、高亮及命中映射。
        SearchResponse<NoteDocument> response = esClient.search(
                SearchRequest.of(
                        req -> req.index(EsIndexConstant.NOTE_INDEX)
                                .size(input.size)
                                .from(input.size * (input.page - 1))
                                .query(
                                        q -> q.multiMatch(mm -> mm.fields("author_name", "title", "content").query(input.keyword()))
                                )
                                .highlight(
                                        h->h.fields("title",f->f)
                                                .fields("content",f->f)
                                                .preTags("<em>")
                                                .postTags("</em>")
                                        )
                ), NoteDocument.class
        );
        int total = (int) response.hits().total().value();
        List<Hit<NoteDocument>> list = response.hits().hits();
        List<SearchHit> listHit = new ArrayList<>();
        for (Hit<NoteDocument> noteDocumentHit : list) {

            NoteDocument source = noteDocumentHit.source();
            Map<String, List<String>> highlight = noteDocumentHit.highlight();

            List<String> titleHighlights=highlight.get("title");
            List<String> contentHighlights=highlight.get("content");

            SearchHit searchHit = new SearchHit(String.valueOf(source.noteId()), source.title(), "", source.authorName(), source.tags(), titleHighlights, contentHighlights);
           listHit.add(searchHit);

        }
        return new SearchPage(listHit,total,response.hits().total().relation().jsonValue(),input.page(),list.size());
    }

    public record SearchInput(String keyword, @Min(1) int page, @Min(1) @Max(100) int size) {
    }


    public record SearchHit(String noteId, String title, String summary, String authorName,
                            List<String> tags, List<String> titleHighlights, List<String> contentHighlights) {
    }

    public record SearchPage(List<SearchHit> items, long total, String totalRelation, int page, int size) {
    }
}
