package com.study.esnotes.service.impl;

import cn.hutool.json.JSONUtil;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.Time;
import co.elastic.clients.elasticsearch._types.aggregations.Aggregate;
import co.elastic.clients.elasticsearch._types.query_dsl.*;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.HighlighterEncoder;
import co.elastic.clients.json.JsonpUtils;
import com.study.esnotes.common.ApiException;
import com.study.esnotes.constant.EsIndexConstant;
import com.study.esnotes.note.Note;
import com.study.esnotes.pojo.es.NoteDocument;
import com.study.esnotes.service.EsPracticeService;
import com.study.esnotes.service.NoteSearch;
import com.study.esnotes.service.NoteSearch.SearchInput;
import com.study.esnotes.service.NoteSearch.SearchPage;
import com.study.esnotes.service.SearchFeatures.*;
import jakarta.annotation.Resource;
import jakarta.validation.constraints.NotBlank;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

/** 新 ES 能力的练习入口；仅替换 TODO 方法体即可接通页面和业务流程。 */
@Slf4j
@Service
public class EsPracticeServiceImpl implements EsPracticeService {

    @Resource
    private ElasticsearchClient esClient;
    /**
     * 搜索筛选、聚合和热门笔记。
     *
     * @param input 全部搜索条件，标签全部满足，日期使用 UTC
     * @return 分页结果及基于全部命中文档的分类/标签计数
     */
    public SearchPage search(SearchInput input) throws IOException {
        BoolQuery.Builder bool = new BoolQuery.Builder()
                .filter(q -> q.term(t -> t.field("status").value("PUBLISHED")));
        if (!input.keyword().isBlank()){
            bool.must(q->q.multiMatch(m->m
                    .fields("title","content","author_name")
                    .query(input.keyword()))

            );
        }
        if (!input.category().isBlank()){
            bool.filter(q->q.term(t->t.field("category").value(input.category())));
        }
        for (@NotBlank String tag : input.tags()) {
            bool.filter(q->q.term(t->t.field("tags").value(tag)));
        }
        if (input.publishedFrom() !=null || input.publishedTo()!=null) {
            bool.filter(q -> q.range(r -> r.date(d -> {
                d.field("published_at").format("strict_date_optional_time");
                if (input.publishedFrom() != null) {
                    d.gte(input.publishedFrom().toInstant(ZoneOffset.UTC).toString());
                }
                if (input.publishedTo() != null) {
                    d.lte(input.publishedTo().toInstant(ZoneOffset.UTC).toString());
                }
                return d;
            })));
        }
        Query baseQuery = bool.build()._toQuery();
        Query query = baseQuery;

        if ("hot".equals(input.sort())){
             query = FunctionScoreQuery.of(f -> f
                    .query(baseQuery)
                    .functions(fn -> fn.fieldValueFactor(v -> v
                            .field("comment_count")
                            .modifier(FieldValueFactorModifier.Log1p)
                            .missing(0.0)
                    ))
                    .functions(fn -> fn.weight(3.0).gauss(g -> g.date(d -> d
                            .field("publidshed_at")
                            .placement(p -> p
                                    .origin("now")
                                    .scale(Time.of(t -> t.time("7d")))
                                    .decay(0.5)
                            )
                    )))
                    .scoreMode(FunctionScoreMode.Sum)
                    .boostMode(FunctionBoostMode.Sum)
            )._toQuery();

        }


        SearchRequest.Builder builder = new SearchRequest.Builder().index(EsIndexConstant.NOTE_INDEX)
                    .query(query)
                    .from((input.page() - 1) * input.size())
                    .size(input.size())
                    .highlight(h -> h.fields("title", f -> f)
                            .fields("content", f -> f)
                            .preTags("<mark>")
                            .postTags("</mark>")
                            .encoder(HighlighterEncoder.Html)

                    );
        switch (input.sort()){
            case "newest"->builder.sort(s->s.field(f->f.field("published_at").order(SortOrder.Desc)));
            case "comments"->builder.sort(s->s.field(f->f.field("commemt_count").order(SortOrder.Desc)));
            default -> builder.sort(s->s.score(f->f.order(SortOrder.Desc)));
        }

        builder.sort(f->f.field(s->s.field("note_id").order(SortOrder.Desc)));

        if (input.facets()){
            builder.aggregations("categories",a->a.terms(t->t.field("category").size(20)))
                    .aggregations("tags",a->a.terms(t->t.field("tags").size(20)));
        }
        SearchRequest request = builder.build();
        log.info("搜索聚合请求：{}", JSONUtil.toJsonPrettyStr(JsonpUtils.toJsonString(request, esClient._jsonpMapper())));
        SearchResponse<NoteDocument> response = esClient.search(request, NoteDocument.class);
        log.info("搜索聚合响应：{}",JSONUtil.toJsonPrettyStr(JsonpUtils.toJsonString(response, esClient._jsonpMapper())));

        List<NoteSearch.SearchHit> items = response.hits().hits().stream().map(hit -> {
            NoteDocument note = hit.source();
            return new NoteSearch.SearchHit(String.valueOf(note.noteId()), note.title(), note.content(),
                    note.authorName(), note.tags(),
                    hit.highlight().getOrDefault("title", List.of()),
                    hit.highlight().getOrDefault("content", List.of()));

        }).toList();

        NoteSearch.Facets facets = input.facets() ? new NoteSearch.Facets(
                readBuckets(response.aggregations().get("categories")),
                readBuckets(response.aggregations().get("tags"))) : null;
        var total = response.hits().total();
        return new SearchPage(items,total.value(),total.relation().jsonValue(), input.page(), input.size(),facets);
    }
    /**
     * 将 keyword 字段的 terms 聚合桶转换为页面数据。
     *
     * @param aggregate ES 返回的字符串 terms 聚合
     * @return 每个分类或标签及其命中文档数
     */
    private List<NoteSearch.Bucket> readBuckets(Aggregate aggregate) {
        return aggregate.sterms().buckets().array().stream()
                .map(bucket -> new NoteSearch.Bucket(bucket.key().stringValue(), bucket.docCount()))
                .toList();
    }
    /**
     * 查找相似的公开笔记。
     *
     * @param note 已通过可见性检查的参照笔记
     * @param size 建议数量
     * @return 公开候选，排除参照笔记
     */
    public List<NoteSearch.SearchHit> related(Note note, int size) {
        // TODO ES-06：标签 should/minimum_should_match，再练 more_like_this；排除自己和非公开内容。
        throw pending("ES-06", "相关推荐");
    }

    /**
     * 获取输入建议。
     *
     * @param prefix 非空的输入内容
     * @return 去重的公开笔记标题
     * @ ES 通信失败
     */
    public List<String> suggestions(String prefix)  {
        // TODO ES-07：match_phrase_prefix，限定 PUBLISHED，只取标题并去重；不记录搜索事件。
        throw pending("ES-07", "输入建议");
    }

    /**
     * 在指定笔记中搜索未删除评论。
     *
     * @param noteId 已通过可见性检查的笔记
     * @param keyword 非空关键词
     * @param page 从 1 开始的页码
     * @param size 每页数量
     * @return 原文和安全高亮分离的结果，保留根楼层与回复对象
     * @ ES 通信失败
     */
    public CommentPage comments(long noteId, String keyword, int page, int size)  {
        // TODO ES-08：独立评论索引，filter noteId/deleted=false，match content，html 编码的 <mark> 高亮。
        throw pending("ES-08", "评论搜索");
    }

    /**
     * 保存一次成功的非空关键词搜索事件。
     *
     * @param event 服务端生成的事件，时间为 UTC
     * @ ES 通信失败
     */
    public void recordEvent(SearchEvent event)  {
        // TODO ES-09：以 eventId 为固定 _id 写入搜索事件索引；调用前后输出 JSON 日志。
        throw pending("ES-09", "搜索事件记录");
    }

    /**
     * 统计窗口内搜索次数最多的关键词。
     *
     * @param from 包含的起点
     * @param to 不包含的终点
     * @return 按实际事件次数降序排列的候选，业务层再过滤敏感词
     * @ ES 通信失败
     */
    public List<TrendingTerm> trending(Instant from, Instant to)  {
        // TODO ES-09：range [from,to) + terms(keyword)，次数来自事件数，不是笔记数。
        throw pending("ES-09", "热搜榜");
    }

    /**
     * 管理员查看搜索统计。
     *
     * @param from 包含的起点
     * @param to 不包含的终点
     * @return UTC 按日搜索量、零结果数及其比例和无结果词
     * @ ES 通信失败
     */
    public Statistics statistics(Instant from, Instant to)  {
        // TODO ES-09：UTC date_histogram + filter(total=0) + terms；无事件时零结果率返回 0。
        throw pending("ES-09", "搜索统计");
    }

    /**
     * 同步笔记及其评论，只有所有操作得到真实 ES 确认才返回。
     *
     * @param projection MySQL 最新快照，非公开笔记及删除评论需要删除 ES 文档
     * @ ES 通信或任意 Bulk 项失败
     */
    public void synchronize(SyncProjectionService.Projection projection)  {
        // TODO ES-10：固定 noteId/commentId 作为 _id；公开内容 upsert，其余 delete（404 幂等成功）。
        // 可复用已有笔记 upsert/delete；逐项检查真实响应，任何失败都抛异常，禁止空实现直接返回。
        throw pending("ES-10", "笔记与评论同步");
    }

    /**
     * 为连续浏览打开快照。
     *
     * @return 新 PIT ID
     * @ ES 通信失败
     */
    public String openPit()  {
        // TODO ES-11：打开笔记读别名的 PIT，keep_alive=2m。
        throw pending("ES-11", "打开搜索快照");
    }

    /**
     * 从同一快照继续查询。
     *
     * @param input 搜索上下文，始终从第一页开始
     * @param pitId 当前 PIT ID
     * @param after 上一批最后一条的原始 sort 值，首批为空
     * @return 最新 PIT ID、下一批 sort 值与结果，hasMore 不能仅凭猜测
     * @ ES 通信失败，PIT 过期应转换为 HTTP 410
     */
    public CursorBatch cursor(SearchInput input, String pitId, List<Object> after)  {
        // TODO ES-11：PIT + search_after，稳定排序包含唯一 tie-breaker；不使用 from 深分页。
        // 续期 keep_alive=2m，返回响应中的最新 PIT ID；通过额外一条判断 hasMore。
        throw pending("ES-11", "连续浏览");
    }

    /**
     * 主动释放搜索快照。
     *
     * @param pitId 当前 PIT ID
     * @ ES 通信失败
     */
    public void closePit(String pitId)  {
        // TODO ES-11：调用 close PIT；已过期按已关闭处理。
        throw pending("ES-11", "关闭搜索快照");
    }

    /**
     * 创建新的笔记与评论版本索引。
     *
     * @param version 管理员指定的版本前缀，例如 notes_v2
     * @ ES 通信或确认失败
     */
    public void createVersion(String version)  {
        // TODO ES-12：创建 version_notes / version_comments，统一显式 mapping/日期/分析器；不删除旧索引。
        throw pending("ES-12", "创建版本索引");
    }

    /**
     * 向新索引回填一批数据库投影。
     *
     * @param version 新版本前缀
     * @param batch 一批笔记及评论，包含非公开/删除状态
     * @ ES 通信或任意 Bulk 项失败
     */
    public void backfill(String version, List<SyncProjectionService.Projection> batch)  {
        // TODO ES-12：只回填公开笔记和未删除评论，固定 ID，逐项检查 Bulk 响应后才返回。
        throw pending("ES-12", "回填版本索引");
    }

    /**
     * 核对新版本的数据与查询。
     *
     * @param version 待核对版本
     * @param expectedNotes 数据库公开笔记数
     * @param expectedComments 数据库公开笔记中的有效评论数
     * @return 是否通过数量、发布范围、排序和样例查询核对
     * @ ES 通信失败
     */
    public boolean verifyVersion(String version, long expectedNotes, long expectedComments)  {
        // TODO ES-12：必要时 refresh 后核对真实 count 与样例查询；仅数量相等还不足以返回 true。
        throw pending("ES-12", "验证版本索引");
    }

    /**
     * 在维护窗口中同时切换读写别名。
     *
     * @param version 已核对的新版本
     * @ ES 通信或未确认成功
     */
    public void switchVersion(String version)  {
        // TODO ES-12：单次 aliases 请求切换笔记/评论读写别名；已有查询与同步必须先统一使用别名。
        // 验证真实响应和别名目标；重试需要幂等；保留所有旧索引，不在此执行清理。
        throw pending("ES-12", "切换版本索引");
    }

    /**
     * 提供统一的未实现反馈。
     *
     * @param exercise 练习编号
     * @param feature 功能名称
     * @return 501 业务异常
     */
    private ApiException pending(String exercise, String feature) {
        return new ApiException(HttpStatus.NOT_IMPLEMENTED, feature + "尚未开放，请完成 " + exercise + " TODO", null);
    }
}
