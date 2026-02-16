package com.study.esproject.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.Script;
import co.elastic.clients.elasticsearch._types.ScriptLanguage;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.*;
import co.elastic.clients.elasticsearch.core.search.HighlightField;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.json.JsonData;
import co.elastic.clients.util.ObjectBuilder;
import com.study.esproject.common.EsIndexConstant;
import com.study.esproject.pojo.Article;
import com.study.starter.common.web.exception.BusinessException;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.language.bm.Lang;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;

/**
 * 文章服务类
 * 提供文章的增删改查、搜索、统计等功能
 *
 * @author hanyangyang
 * @since 2026/1/1
 */
@Slf4j
@Service
public class ArticleService {

    @Resource
    private ElasticsearchClient elasticsearchClient;

    @Resource
    private SensitiveWordFilterService sensitiveWordFilterService;

    /**
     * 发表文章
     *
     * @param article 文章对象
     * @throws IOException ES操作异常
     */
    public void publishArticle(Article article) throws IOException {
        // 参数校验
        validateArticle(article);

        // 敏感词过滤
        filterSensitiveWords(article);

        // 设置默认值
        article.setPublishTime(LocalDateTime.now());
        article.setUpdateTime(LocalDateTime.now());
        article.setStatus("PUBLISHED");
        article.setViewCount(0);
        article.setLikeCount(0);
        article.setCollectCount(0);
        article.setCommentCount(0);

        if (article.getAllowComment() == null) {
            article.setAllowComment(true);
        }

        if (article.getVisibility() == null) {
            article.setVisibility("PUBLIC");
        }

        // 生成唯一 Long 型 ID，并写入文档与 _source，便于列表跳详情
        long articleId = Math.abs(UUID.randomUUID().getMostSignificantBits());
        article.setId(articleId);

        IndexRequest<Article> indexRequest = new IndexRequest.Builder<Article>()
                .index(EsIndexConstant.INDEX_ARTICLE)
                .id(String.valueOf(articleId))
                .document(article)
                .build();

        log.info("[发表文章] DSL: {}", indexRequest.toString());
        elasticsearchClient.index(indexRequest);
    }

    /**
     * 编辑文章
     *
     * @param article 文章对象
     * @throws IOException ES操作异常
     */
    public void editArticle(Article article) throws IOException {
        // 参数校验
        if (Objects.isNull(article) || Objects.isNull(article.getId())) {
            throw new BusinessException("文章ID不能为空");
        }

        // 敏感词过滤
        filterSensitiveWords(article);

        // 更新时间
        article.setUpdateTime(LocalDateTime.now());

        UpdateRequest<Article, Article> updateRequest = new UpdateRequest.Builder<Article, Article>()
                .index(EsIndexConstant.INDEX_ARTICLE)
                .id(String.valueOf(article.getId()))
                .doc(article)
                .build();

        log.info("[编辑文章] DSL: {}", updateRequest.toString());
        elasticsearchClient.update(updateRequest, Article.class);
    }

    /**
     * 删除文章
     *
     * @param articleId 文章ID
     * @throws IOException ES操作异常
     */
    public void deleteArticle(Long articleId) throws IOException {
        if (Objects.isNull(articleId)) {
            throw new BusinessException("文章ID不能为空");
        }

        DeleteRequest deleteRequest = new DeleteRequest.Builder()
                .index(EsIndexConstant.INDEX_ARTICLE)
                .id(String.valueOf(articleId))
                .build();

        log.info("[删除文章] DSL: {}", deleteRequest.toString());
        elasticsearchClient.delete(deleteRequest);
    }

    /**
     * 根据ID获取文章详情
     *
     * @param articleId 文章ID
     * @return 文章对象
     * @throws IOException ES操作异常
     */
    public Article getArticleById(Long articleId) throws IOException {
        if (Objects.isNull(articleId)) {
            throw new BusinessException("文章ID不能为空");
        }

        GetRequest getRequest = new GetRequest.Builder()
                .index(EsIndexConstant.INDEX_ARTICLE)
                .id(String.valueOf(articleId))
                .build();
        log.info("根据id获取文章dsl:{}", getRequest);
        GetResponse<Article> response = elasticsearchClient.get(getRequest, Article.class);

        if (!response.found()) {
            throw new BusinessException("文章不存在");
        }

        return response.source();
    }

    /**
     * 全文搜索文章
     *
     * @param keyword 搜索关键词（可为空，为空时执行match all查询）
     * @param page    页码
     * @param size    每页大小
     * @return 文章列表
     * @throws IOException ES操作异常
     */
    public List<Article> searchArticles(String keyword, int page, int size) throws IOException {
        // 构建查询条件
        Query query;
        if (StringUtils.hasText(keyword)) {
            // 关键词不为空时执行多字段搜索
            query = Query.of(q -> q.multiMatch(m -> m
                    .query(keyword)
                    .fields("title", "content", "tags", "authorName")
            ));
        } else {
            // 关键词为空时执行match all查询
            query = Query.of(q -> q.matchAll(m -> m));
        }

        HashMap<String,HighlightField> highlightFiledMap = new HashMap<>();
        highlightFiledMap.put("title", new HighlightField.Builder().matchedFields("title").build());
        highlightFiledMap.put("content", new HighlightField.Builder().matchedFields("content").build());

        SearchRequest searchRequest = new SearchRequest.Builder()
                .index(EsIndexConstant.INDEX_ARTICLE)
                .query(query)
                .highlight(h -> h.fields(highlightFiledMap)
                        .numberOfFragments(0)
                        .fragmentSize(Integer.MAX_VALUE)// 这两个参数设置的作用是获取整段内容，而不是片段
                        .preTags("<em class=\"highlight\">").postTags("</em>"))
                .from(page * size)
                .size(size)
                .sort(s -> s.field(f -> f.field("publishTime").order(co.elastic.clients.elasticsearch._types.SortOrder.Desc)))
                .build();

        log.info("[搜索文章] DSL: {}", searchRequest.toString());

        SearchResponse<Article> response = elasticsearchClient.search(searchRequest, Article.class);

        List<Article> articles = new ArrayList<>();
        for (Hit<Article> hit : response.hits().hits()) {
            Article a = hit.source();
            if (a != null) {
                a.setId(Long.parseLong(hit.id()));
                Map<String, List<String>> highlight = hit.highlight();
                highlight.forEach((k,v) -> {
                            if ("title".equals(k)) {
                                String highlightTitle = v.getFirst();
                                a.setTitle(highlightTitle);
                            } else if ("content".equals(k)) {
                                String highlightContent = v.getFirst();
                                a.setContent(highlightContent);
                            }
                        });
                articles.add(a);
            }

        }

        return articles;
    }

    /**
     * 根据标签搜索文章
     *
     * @param tag  标签
     * @param page 页码
     * @param size 每页大小
     * @return 文章列表
     * @throws IOException ES操作异常
     */
    public List<Article> searchByTag(String tag, int page, int size) throws IOException {
        if (!StringUtils.hasText(tag)) {
            throw new BusinessException("标签不能为空");
        }

        Query query = Query.of(q -> q.term(t -> t.field("tags").value(tag)));

        SearchRequest searchRequest = new SearchRequest.Builder()
                .index(EsIndexConstant.INDEX_ARTICLE)
                .query(query)
                .from(page * size)
                .size(size)
                .sort(s -> s.field(f -> f.field("publishTime").order(co.elastic.clients.elasticsearch._types.SortOrder.Desc)))
                .build();

        SearchResponse<Article> response = elasticsearchClient.search(searchRequest, Article.class);

        List<Article> articles = new ArrayList<>();
        for (Hit<Article> hit : response.hits().hits()) {
            Article a = hit.source();
            if (a != null) {
                if (a.getId() == null && hit.id() != null) {
                    try {
                        a.setId(Long.parseLong(hit.id()));
                    } catch (NumberFormatException ignored) {
                    }
                }
                articles.add(a);
            }
        }

        return articles;
    }

    /**
     * 获取热门文章（按浏览量排序）
     *
     * @param size 返回数量
     * @return 文章列表
     * @throws IOException ES操作异常
     */
    public List<Article> getHotArticles(int size) throws IOException {
        SearchRequest searchRequest = new SearchRequest.Builder()
                .index(EsIndexConstant.INDEX_ARTICLE)
                .query(q -> q.matchAll(m -> m))
                .size(size)
                .sort(s -> s.field(f -> f.field("viewCount").order(co.elastic.clients.elasticsearch._types.SortOrder.Desc)))
                .build();

        SearchResponse<Article> response = elasticsearchClient.search(searchRequest, Article.class);

        List<Article> articles = new ArrayList<>();
        for (Hit<Article> hit : response.hits().hits()) {
            Article a = hit.source();
            if (a != null) {
                if (a.getId() == null && hit.id() != null) {
                    try {
                        a.setId(Long.parseLong(hit.id()));
                    } catch (NumberFormatException ignored) {
                    }
                }
                articles.add(a);
            }
        }

        return articles;
    }

    /**
     * 增加文章浏览量
     *
     * @param articleId 文章ID
     * @throws IOException ES操作异常
     */
    public void increaseViewCount(Long articleId) throws IOException {
        if (Objects.isNull(articleId)) {
            throw new BusinessException("文章ID不能为空");
        }

//        UpdateRequest<Article, Article> updateRequest = new UpdateRequest.Builder<Article, Article>()
//                .index(EsIndexConstant.INDEX_ARTICLE)
//                .id(String.valueOf(articleId))
//                .script(s -> s.inline(i -> i
//                        .source("ctx._source.viewCount += 1")))
//                .build();

        //elasticsearchClient.update(updateRequest, Article.class);
    }

    /**
     * 点赞文章
     *
     * @param articleId 文章ID
     * @throws IOException ES操作异常
     */
    public void likeArticle(Long articleId) throws IOException {
        if (Objects.isNull(articleId)) {
            throw new BusinessException("文章ID不能为空");
        }

        UpdateRequest<Article, Article> updateRequest = new UpdateRequest.Builder<Article, Article>()
                .index(EsIndexConstant.INDEX_ARTICLE)
                .id(String.valueOf(articleId))
                /*
                使用脚本进行更新，对应语法
                POST /article/_update/80072419180985649 {"script":{"source":"ctx._source.likeCount += 1","params":{"count":4},"lang":"painless"}}
                 */
                .script(new Function<Script.Builder, ObjectBuilder<Script>>() {
                    @Override
                    public ObjectBuilder<Script> apply(Script.Builder builder) {
                        return builder.source("ctx._source.likeCount += 1")
                                // 设置参数，当前这个场景中应该可以忽略
                                .params("count", JsonData.fromJson("4"))
                                .lang("painless");
                    }
                }).build();
        log.info("喜欢文档，更新DSL:{}",updateRequest);


        elasticsearchClient.update(updateRequest, Article.class);
    }

    /**
     * 取消点赞文章
     *
     * @param articleId 文章ID
     * @throws IOException ES操作异常
     */
    public void unlikeArticle(Long articleId) throws IOException {
        if (Objects.isNull(articleId)) {
            throw new BusinessException("文章ID不能为空");
        }

//        UpdateRequest<Article, Article> updateRequest = new UpdateRequest.Builder<Article, Article>()
//                .index(EsIndexConstant.INDEX_ARTICLE)
//                .id(String.valueOf(articleId))
//                .script(s -> s.inline(i -> i
//                        .source("if (ctx._source.likeCount > 0) { ctx._source.likeCount -= 1 }")))
//                .build();
//
//        elasticsearchClient.update(updateRequest, Article.class);
    }

    /**
     * 收藏文章
     *
     * @param articleId 文章ID
     * @throws IOException ES操作异常
     */
    public void collectArticle(Long articleId) throws IOException {
        if (Objects.isNull(articleId)) {
            throw new BusinessException("文章ID不能为空");
        }

        UpdateRequest<Article, Article> updateRequest = new UpdateRequest.Builder<Article, Article>()
                .index(EsIndexConstant.INDEX_ARTICLE)
                .id(String.valueOf(articleId))
                .script(s->s.source("ctx._source.collectCount+=1")
                        .lang(ScriptLanguage.Painless.Painless))
                .build();
        log.info("收藏文档，更新DSL:{}",updateRequest);

        elasticsearchClient.update(updateRequest, Article.class);
    }

    /**
     * 校验文章参数
     *
     * @param article 文章对象
     */
    private void validateArticle(Article article) {
        if (Objects.isNull(article)) {
            throw new BusinessException("文章对象不能为空");
        }

        if (!StringUtils.hasText(article.getTitle())) {
            throw new BusinessException("文章标题不能为空");
        }

        if (!StringUtils.hasText(article.getContent())) {
            throw new BusinessException("文章内容不能为空");
        }

        if (Objects.isNull(article.getAuthorId())) {
            throw new BusinessException("作者ID不能为空");
        }

        if (!StringUtils.hasText(article.getAuthorName())) {
            throw new BusinessException("作者姓名不能为空");
        }
    }

    /**
     * 应用启动时初始化敏感词过滤器
     */
    @PostConstruct
    public void initSensitiveWordFilter() {
        try {
            sensitiveWordFilterService.initSensitiveWords();
            log.info("文章服务敏感词过滤器初始化完成");
        } catch (Exception e) {
            log.error("初始化敏感词过滤器失败", e);
        }
    }

    /**
     * 敏感词过滤
     *
     * @param article 文章对象
     */
    private void filterSensitiveWords(Article article) {
        if (sensitiveWordFilterService != null) {
            article.setTitle(sensitiveWordFilterService.filterSensitiveWords(article.getTitle()));
            article.setContent(sensitiveWordFilterService.filterSensitiveWords(article.getContent()));
        }
    }
}