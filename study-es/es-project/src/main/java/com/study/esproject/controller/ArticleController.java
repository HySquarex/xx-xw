package com.study.esproject.controller;

import com.study.esproject.pojo.Article;
import com.study.esproject.service.ArticleService;
import com.study.starter.common.web.base.R;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * @author hanyangyang
 * @since 2026/1/1
 **/
@RestController
@RequestMapping("/article")
public class ArticleController {

    @Resource
    private ArticleService articleService;

    @PostMapping("/publish")
    public R publishArticle(@RequestBody Article article) throws IOException {
        articleService.publishArticle(article);
        return R.success();
    }

    @PostMapping("/edit")
    public R editArticle(@RequestBody Article article){
        articleService.editArticle(article);
        return R.success();
    }

}
