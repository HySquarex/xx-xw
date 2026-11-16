package com.study.esnotes.search;

import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.study.esnotes.constant.EsIndexConstant;
import com.study.esnotes.pojo.es.NoteDocument;
import java.io.IOException;
import java.util.List;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.TotalHitsRelation;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.HighlightQuery;
import org.springframework.data.elasticsearch.core.query.highlight.Highlight;
import org.springframework.data.elasticsearch.core.query.highlight.HighlightField;
import org.springframework.data.elasticsearch.core.query.highlight.HighlightParameters;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
public class SpringDataNoteSearchService implements NoteSearch {
    private final ElasticsearchOperations operations;


    /**
     * 创建 Spring Data 搜索实现，复用已有客户端对应的模板。
     *
     * @param operations Spring Data Elasticsearch 操作入口
     */
    public SpringDataNoteSearchService(ElasticsearchOperations operations) {
        this.operations = operations;

    }

    /**
     * 使用 Spring Data 模板执行全文查询、发布状态过滤、分页和高亮。
     *
     * @param input 关键词和分页条件
     * @return 与原生实现相同结构的搜索结果
     * @throws IOException 请求或响应日志序列化失败
     */
    @Override
    public SearchPage search(SearchInput input) throws IOException {
        Query query = Query.of(q->q.matchAll(all->all));
        if (StringUtils.hasLength(input.keyword())){
            query = Query.of(
                    q->q.multiMatch(
                            match->match.fields("title","content").query(input.keyword())
                    )
            );
        }
        Query finalQuery = query;
        // 高亮配置
        HighlightParameters parameters = HighlightParameters.builder()
                .withPreTags("<mark>").withPostTags("</mark>").withEncoder("html").build();
        Highlight highlight = new Highlight(parameters,List.of(new HighlightField("title"),new HighlightField("content")));
        HighlightQuery highlightQuery = new HighlightQuery(highlight,NoteDocument.class);

        // 这里为什么叫nativeQuery呢？实际上可以看一下，这里withQuery的入参的导包实际上是es原生api的包
        NativeQuery nativeQuery = NativeQuery.builder()
                .withQuery(
                        builder -> builder.bool(
                                bool -> bool.must(finalQuery)
                                        .filter(filter -> filter.term(term -> term.field("status").value("PUBLISHED")))
                        )
                ).withPageable(PageRequest.of(input.page(), input.size()))
                .withSort(sort -> sort.score(score -> score.order(SortOrder.Desc)))
                .withSort(sort -> sort.field(field -> field.field("note_id").order(SortOrder.Desc)))
                .withHighlightQuery(highlightQuery).build();
        // 这里第一个参数的导包是spring data es中定义的query的导包
        SearchHits<NoteDocument> searchHits = operations.search(nativeQuery, NoteDocument.class,IndexCoordinates.of(EsIndexConstant.NOTE_INDEX));
        List<SearchHit> list = searchHits.getSearchHits().stream().map(hit -> {
            NoteDocument document = hit.getContent();
            return new SearchHit(String.valueOf(document.noteId()), document.title(), document.content(),
                    document.authorName(), document.tags(), hit.getHighlightField("title"), hit.getHighlightField("content"));
        }).toList();
        String totalRelation = searchHits.getTotalHitsRelation() == TotalHitsRelation.EQUAL_TO ? "eq" : "gte";
        return new SearchPage(list,searchHits.getTotalHits(),totalRelation, input.page(), input.size());
    }
}
