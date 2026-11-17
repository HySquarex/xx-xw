package com.study.esnotes.search;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.houbb.heaven.util.util.JsonUtil;
import com.study.esnotes.constant.EsIndexConstant;
import com.study.esnotes.pojo.es.NoteDocument;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchClients;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.*;
import org.springframework.data.elasticsearch.core.document.Document;
import org.springframework.data.elasticsearch.core.index.AliasAction;
import org.springframework.data.elasticsearch.core.index.AliasActionParameters;
import org.springframework.data.elasticsearch.core.index.AliasActions;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.HighlightQuery;
import org.springframework.data.elasticsearch.core.query.UpdateQuery;
import org.springframework.data.elasticsearch.core.query.UpdateResponse;
import org.springframework.data.elasticsearch.core.query.highlight.Highlight;
import org.springframework.data.elasticsearch.core.query.highlight.HighlightField;
import org.springframework.data.elasticsearch.core.query.highlight.HighlightParameters;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@AllArgsConstructor
public class SpringDataNoteSearchService implements NoteSearch {
    private final ElasticsearchOperations operations;


    @Override
    public void initializeIndex() {
        // 这里可以通过spring data 自动创建，也可以手动创建
        // 直接文档实体创建索引，前提是实体上要加上对应的注解
        IndexOperations indexOperations = operations.indexOps(NoteDocument.class);
        // 创建索引
        boolean b = indexOperations.create();

        // 索引操作参数，配置什么索引别名，什么索引名称
        AliasActionParameters aliasActionParameters = AliasActionParameters.builder().withAliases("note").withIndices(EsIndexConstant.NOTE_INDEX).build();
        // 索引别名操作，删除/移除，这里针对的索引操作别名，相当于为索引增加或者删除别名，还可以为别名删除索引使用RemoveIndex方法
        AliasAction.Add aliasAction = new AliasAction.Add(aliasActionParameters);
        indexOperations.alias(new AliasActions(aliasAction));
    }

    @Override
    public void upsert(NoteDocument document) {
        // 部分更新切要求有_id对应的字段，没有upsert语义
       // operations.update(document,IndexCoordinates.of(EsIndexConstant.NOTE_INDEX));
        Map<String, Object> fieldMap = BeanUtil.beanToMap(document);
        UpdateQuery updateQuery = UpdateQuery.builder(String.valueOf(document.noteId()))
                .withDocAsUpsert(true)
                .withDocument(Document.from(fieldMap)).build();
        UpdateResponse updateResponse = operations.update(updateQuery);
    }


    @Override
    public void delete(String noteId) throws IOException {
        operations.delete(noteId,NoteDocument.class);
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
        if (input.advanced()) {
            // TODO ES-04/05：用 NativeQuery 补齐相同的筛选、排序和聚合，不能忽略条件。
            throw new com.study.esnotes.common.ApiException(org.springframework.http.HttpStatus.NOT_IMPLEMENTED,
                    "Spring Data 筛选与热门搜索尚未完成，请完成 ES-04/05 TODO", null);
        }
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
                ).withPageable(PageRequest.of(input.page() - 1, input.size()))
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
