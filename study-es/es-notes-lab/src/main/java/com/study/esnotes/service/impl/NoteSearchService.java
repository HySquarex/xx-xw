package com.study.esnotes.service.impl;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.DeleteRequest;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.UpdateRequest;
import co.elastic.clients.elasticsearch.core.search.HighlighterEncoder;
import co.elastic.clients.json.JsonpUtils;
import co.elastic.clients.util.ObjectBuilder;
import com.study.esnotes.common.ApiException;
import com.study.esnotes.constant.EsIndexConstant;
import com.study.esnotes.pojo.es.NoteDocument;
import com.study.esnotes.service.EsPracticeService;
import com.study.esnotes.service.NoteSearch;
import com.study.esnotes.util.EsUtils;
import jakarta.annotation.Resource;
import java.io.IOException;
import java.util.List;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class NoteSearchService implements NoteSearch {
    private static final Logger log = LoggerFactory.getLogger(NoteSearchService.class);

    @Resource
    private ElasticsearchClient esClient;
    @Resource
    private EsPracticeService practice;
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
     * 使用原生 Java 客户端搜索公开笔记。
     *
     * @param input 关键词和分页条件
     * @return 搜索结果，原文与高亮分开
     * @throws IOException ES 通信失败
     */
    @Override
    public SearchPage search(SearchInput input) throws IOException {
        if (input.advanced()) {
            return practice.search(input);
        }
        Query textQuery = Query.of(query -> query.matchAll(all -> all));
        if (input.keyword() != null && !input.keyword().isBlank()) {
            textQuery = Query.of(query -> query.multiMatch(match -> match
                    .fields("authorName", "title", "content").query(input.keyword())));
        }
        Query match = textQuery;
        SearchRequest request = SearchRequest.of(builder -> builder.index(EsIndexConstant.NOTE_INDEX)
                .size(input.size()).from((input.page() - 1) * input.size())
                .query(query -> query.bool(bool -> bool.must(match)
                        .filter(filter -> filter.term(term -> term.field("status").value("PUBLISHED")))))
                .sort(sort -> sort.score(score -> score.order(SortOrder.Desc)))
                .sort(sort -> sort.field(field -> field.field("note_id").order(SortOrder.Desc)))
                .highlight(highlight -> highlight.fields("title", field -> field).fields("content", field -> field)
                        .preTags("<mark>").postTags("</mark>").encoder(HighlighterEncoder.Html)));
        log.info("原生 ES 搜索请求={}", JsonpUtils.toJsonString(request, esClient._jsonpMapper()));
        SearchResponse<NoteDocument> response = esClient.search(request, NoteDocument.class);
        log.info("原生 ES 搜索响应={}", JsonpUtils.toJsonString(response, esClient._jsonpMapper()));
        List<SearchHit> items = response.hits().hits().stream().map(hit -> {
            NoteDocument document = hit.source();
            return new SearchHit(String.valueOf(document.noteId()), document.title(), document.content(),
                    document.authorName(), document.tags(), hit.highlight().getOrDefault("title", List.of()),
                    hit.highlight().getOrDefault("content", List.of()));
        }).toList();
        return new SearchPage(items, response.hits().total().value(), response.hits().total().relation().jsonValue(),
                input.page(), input.size());
    }
}
