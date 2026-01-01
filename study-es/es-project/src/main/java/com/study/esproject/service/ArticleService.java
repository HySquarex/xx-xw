package com.study.esproject.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import co.elastic.clients.elasticsearch.core.UpdateRequest;
import com.study.esproject.common.EsIndexConstant;
import com.study.esproject.pojo.Article;
import com.study.starter.common.web.exception.BusinessException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Objects;
import java.util.UUID;

/**
 * @author hanyangyang
 * @since 2026/1/1
 **/
@Slf4j
@Service
public class ArticleService {

    @Resource
    private ElasticsearchClient elasticsearchClient;

    public void publishArticle(Article article) throws IOException {
        IndexRequest indexRequest = new IndexRequest.Builder()
                .index(EsIndexConstant.INDEX_ARTICLE)
                .id(UUID.randomUUID().toString())
                .document(article).build();
        log.info("[发表文章] dsl:{}",indexRequest);
        elasticsearchClient.index(indexRequest);
    }

    public void editArticle(Article article){
        if (Objects.isNull(article) || Objects.isNull(article.getId())){
            throw new BusinessException("文章id不能为空");
        }
        UpdateRequest updateRequest = new UpdateRequest.Builder().index(EsIndexConstant.INDEX_ARTICLE).id(String.valueOf(article.getId())).doc(article).build();
        log.info("[编辑文章]：dsl:{}",updateRequest);
    }


}
