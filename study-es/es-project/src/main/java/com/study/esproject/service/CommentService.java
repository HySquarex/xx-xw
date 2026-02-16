package com.study.esproject.service;

import cn.hutool.core.util.IdUtil;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ScriptLanguage;
import co.elastic.clients.elasticsearch._types.query_dsl.IdsQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.*;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.util.ObjectBuilder;
import com.study.esproject.common.EsIndexConstant;
import com.study.esproject.pojo.Article;
import com.study.esproject.pojo.Comment;
import com.study.starter.common.web.exception.BusinessException;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.IdGenerator;
import org.springframework.util.SimpleIdGenerator;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

/**
 * 评论服务类
 * 提供评论的增删改查、点赞等功能
 * 
 * @author hanyangyang
 * @since 2026/1/1
 */
@Slf4j
@Service
public class CommentService {

    @Resource
    private ElasticsearchClient elasticsearchClient;
    
    @Resource
    private SensitiveWordFilterService sensitiveWordFilterService;



    /**
     * 发表评论
     * 
     * @param comment 评论对象
     * @throws IOException ES操作异常
     */
    public void postComment(Comment comment) throws IOException {
        // 参数校验
        validateComment(comment);
        
        // 敏感词过滤
        filterSensitiveWords(comment);
        
        // 设置默认值
        comment.setCreateTime(LocalDateTime.now());
        comment.setUpdateTime(LocalDateTime.now());
        comment.setStatus("NORMAL");
        comment.setLikeCount(0);
        comment.setId(IdUtil.getSnowflakeNextId());
        
        if (comment.getParentId() == null) {
            comment.setParentId(0L); // 顶级评论
        }
        
        IndexRequest<Comment> indexRequest = new IndexRequest.Builder<Comment>()
                .index(EsIndexConstant.INDEX_COMMENT)
                .id(String.valueOf(comment.getId()))
                .document(comment)
                .build();
        
        log.info("[发表评论] DSL: {}", indexRequest.toString());
        elasticsearchClient.index(indexRequest);

        // 更新评论数
        UpdateRequest updateRequest = new UpdateRequest.Builder<Article,Article>()
                .index(EsIndexConstant.INDEX_ARTICLE)
                .id(String.valueOf(comment.getArticleId()))
                .script(s->s.source("ctx._source.collectCount+=1")
                        .lang(ScriptLanguage.Painless.Painless))
                .build();
        log.info("【增加文档评论数】dsl:{}",updateRequest);
        elasticsearchClient.update(updateRequest, Article.class);

    }

    /**
     * 删除评论
     * 
     * @param commentId 评论ID
     * @throws IOException ES操作异常
     */
    public void deleteComment(Long commentId) throws IOException {
        if (Objects.isNull(commentId)) {
            throw new BusinessException("评论ID不能为空");
        }

        Query query = Query.of(q -> q.ids(IdsQuery.of(new Function<IdsQuery.Builder, ObjectBuilder<IdsQuery>>() {
            @Override
            public ObjectBuilder<IdsQuery> apply(IdsQuery.Builder builder) {
                return builder.values(String.valueOf(commentId));
            }
        })));
        SearchRequest searchRequest = new SearchRequest.Builder()
                .index(EsIndexConstant.INDEX_COMMENT)
                .query(query)
                .build();
        log.info("【根据id查询评论】dsl:{}",searchRequest);
        SearchResponse<Comment> searchResponse = elasticsearchClient.search(searchRequest, Comment.class);
        Comment source = searchResponse.hits().hits().getFirst().source();
        Long articleId = source.getArticleId();

        // 删除评论
        DeleteRequest deleteRequest = new DeleteRequest.Builder()
                .index(EsIndexConstant.INDEX_COMMENT)
                .id(String.valueOf(commentId))
                .build();
        
        log.info("[删除评论] DSL: {}", deleteRequest.toString());
        elasticsearchClient.delete(deleteRequest);

        // 更新评论数
        UpdateRequest updateRequest = new UpdateRequest.Builder<Article,Article>()
                .index(EsIndexConstant.INDEX_ARTICLE)
                .id(String.valueOf(articleId))
                .script(s->s.source("ctx._source.collectCount-=1")
                        .lang(ScriptLanguage.Painless.Painless))
                .build();
        log.info("【删除评论，减少文档评论数】dsl:{}",updateRequest);
        elasticsearchClient.update(updateRequest, Article.class);
    }
    
    /**
     * 根据文章ID获取评论列表（支持分页）
     * 
     * @param articleId 文章ID
     * @param page 页码
     * @param size 每页大小
     * @return 评论列表
     * @throws IOException ES操作异常
     */
    public List<Comment> getCommentsByArticleId(Long articleId, int page, int size) throws IOException {
        if (Objects.isNull(articleId)) {
            throw new BusinessException("文章ID不能为空");
        }
        
        Query query = Query.of(q -> q.term(t -> t.field("articleId").value(articleId)));
        
        SearchRequest searchRequest = new SearchRequest.Builder()
                .index(EsIndexConstant.INDEX_COMMENT)
                .query(query)
                .from(page * size)
                .size(size)
                .sort(s -> s.field(f -> f.field("createTime").order(co.elastic.clients.elasticsearch._types.SortOrder.Asc)))
                .build();
        
        SearchResponse<Comment> response = elasticsearchClient.search(searchRequest, Comment.class);
        
        List<Comment> comments = new ArrayList<>();
        for (Hit<Comment> hit : response.hits().hits()) {
            comments.add(hit.source());
        }
        
        return buildCommentTree(comments);
    }
    
    /**
     * 获取顶级评论列表
     * 
     * @param articleId 文章ID
     * @param page 页码
     * @param size 每页大小
     * @return 顶级评论列表
     * @throws IOException ES操作异常
     */
    public List<Comment> getTopLevelComments(Long articleId, int page, int size) throws IOException {
        if (Objects.isNull(articleId)) {
            throw new BusinessException("文章ID不能为空");
        }
        
        // 查询顶级评论（parentId = 0）
        Query query = Query.of(q -> q.bool(b -> b
                .must(m -> m.term(t -> t.field("articleId").value(articleId)))
                .must(m -> m.term(t -> t.field("parentId").value(0)))
        ));
        
        SearchRequest searchRequest = new SearchRequest.Builder()
                .index(EsIndexConstant.INDEX_COMMENT)
                .query(query)
                .from(page * size)
                .size(size)
                .sort(s -> s.field(f -> f.field("createTime").order(co.elastic.clients.elasticsearch._types.SortOrder.Asc)))
                .build();
        
        SearchResponse<Comment> response = elasticsearchClient.search(searchRequest, Comment.class);
        
        List<Comment> comments = new ArrayList<>();
        for (Hit<Comment> hit : response.hits().hits()) {
            Comment comment = hit.source();
            // 为每个顶级评论加载子评论
            comment.setReplies(getChildComments(comment.getId()));
            comments.add(comment);
        }
        
        return comments;
    }
    
    /**
     * 获取子评论
     * 
     * @param parentId 父评论ID
     * @return 子评论列表
     * @throws IOException ES操作异常
     */
    private List<Comment> getChildComments(Long parentId) throws IOException {
        Query query = Query.of(q -> q.term(t -> t.field("parentId").value(parentId)));
        
        SearchRequest searchRequest = new SearchRequest.Builder()
                .index(EsIndexConstant.INDEX_COMMENT)
                .query(query)
                .size(100) // 限制子评论数量
                .sort(s -> s.field(f -> f.field("createTime").order(co.elastic.clients.elasticsearch._types.SortOrder.Asc)))
                .build();
        
        SearchResponse<Comment> response = elasticsearchClient.search(searchRequest, Comment.class);
        
        List<Comment> childComments = new ArrayList<>();
        for (Hit<Comment> hit : response.hits().hits()) {
            childComments.add(hit.source());
        }
        
        return childComments;
    }
    
    /**
     * 构建评论树结构
     * 
     * @param comments 所有评论列表
     * @return 树形结构的评论列表
     */
    private List<Comment> buildCommentTree(List<Comment> comments) {
        // 这里可以实现更复杂的树形结构构建逻辑
        // 目前简化处理，直接返回平铺结构
        return comments;
    }
    
    /**
     * 点赞评论
     * 
     * @param commentId 评论ID
     * @throws IOException ES操作异常
     */
    public void likeComment(Long commentId) throws IOException {
        if (Objects.isNull(commentId)) {
            throw new BusinessException("评论ID不能为空");
        }
        
//        UpdateRequest<Comment, Comment> updateRequest = new UpdateRequest.Builder<Comment, Comment>()
//                .index(EsIndexConstant.INDEX_COMMENT)
//                .id(String.valueOf(commentId))
//                .script(s -> s.inline(i -> i
//                        .source("ctx._source.likeCount += 1")))
//                .build();
//
//        elasticsearchClient.update(updateRequest, Comment.class);
    }
    
    /**
     * 取消点赞评论
     * 
     * @param commentId 评论ID
     * @throws IOException ES操作异常
     */
    public void unlikeComment(Long commentId) throws IOException {
        if (Objects.isNull(commentId)) {
            throw new BusinessException("评论ID不能为空");
        }
        
//        UpdateRequest<Comment, Comment> updateRequest = new UpdateRequest.Builder<Comment, Comment>()
//                .index(EsIndexConstant.INDEX_COMMENT)
//                .id(String.valueOf(commentId))
//                .script(s -> s.inline(i -> i
//                        .source("if (ctx._source.likeCount > 0) { ctx._source.likeCount -= 1 }")))
//                .build();
//
//        elasticsearchClient.update(updateRequest, Comment.class);
    }
    
    /**
     * 校验评论参数
     * 
     * @param comment 评论对象
     */
    private void validateComment(Comment comment) {
        if (Objects.isNull(comment)) {
            throw new BusinessException("评论对象不能为空");
        }
        
        if (Objects.isNull(comment.getArticleId())) {
            throw new BusinessException("文章ID不能为空");
        }
        
        if (!StringUtils.hasText(comment.getContent())) {
            throw new BusinessException("评论内容不能为空");
        }
        
        if (Objects.isNull(comment.getUserId())) {
            throw new BusinessException("用户ID不能为空");
        }
        
        if (!StringUtils.hasText(comment.getUserName())) {
            throw new BusinessException("用户名不能为空");
        }
    }
    
    /**
     * 应用启动时初始化敏感词过滤器
     */
    @PostConstruct
    public void initSensitiveWordFilter() {
        try {
            sensitiveWordFilterService.initSensitiveWords();
            log.info("评论服务敏感词过滤器初始化完成");
        } catch (Exception e) {
            log.error("初始化敏感词过滤器失败", e);
        }
    }
    
    /**
     * 敏感词过滤
     * 
     * @param comment 评论对象
     */
    private void filterSensitiveWords(Comment comment) {
        if (sensitiveWordFilterService != null) {
            comment.setContent(sensitiveWordFilterService.filterSensitiveWords(comment.getContent()));
        }
    }
}