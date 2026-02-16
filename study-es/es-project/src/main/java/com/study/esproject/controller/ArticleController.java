package com.study.esproject.controller;

import com.study.esproject.pojo.Article;
import com.study.esproject.service.ArticleService;
import com.study.starter.common.web.base.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

/**
 * 文章控制器
 * 提供文章相关的RESTful API接口
 * 
 * @author hanyangyang
 * @since 2026/1/1
 */
@Tag(name = "文章管理", description = "文章的增删改查、搜索等相关接口")
@RestController
@RequestMapping("/api/article")
public class ArticleController {

    @Resource
    private ArticleService articleService;

    /**
     * 发表文章
     * 
     * @param article 文章对象
     * @return 操作结果
     */
    @Operation(summary = "发表文章", description = "创建新的文章")
    @PostMapping("/publish")
    public R publishArticle(@RequestBody Article article) {
        try {
            articleService.publishArticle(article);
            return R.success("文章发表成功");
        } catch (IOException e) {
            return R.fail("发表文章失败: " + e.getMessage());
        }
    }

    /**
     * 编辑文章
     * 
     * @param article 文章对象
     * @return 操作结果
     */
    @Operation(summary = "编辑文章", description = "修改已有文章")
    @PutMapping("/edit")
    public R editArticle(@RequestBody Article article) {
        try {
            articleService.editArticle(article);
            return R.success("文章编辑成功");
        } catch (IOException e) {
            return R.fail("编辑文章失败: " + e.getMessage());
        }
    }
    
    /**
     * 删除文章
     * 
     * @param id 文章ID
     * @return 操作结果
     */
    @Operation(summary = "删除文章", description = "删除指定文章")
    @DeleteMapping("/{id}")
    public R deleteArticle(
            @Parameter(description = "文章ID") @PathVariable Long id) {
        try {
            articleService.deleteArticle(id);
            return R.success("文章删除成功");
        } catch (IOException e) {
            return R.fail("删除文章失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取文章详情
     * 
     * @param id 文章ID
     * @return 文章详情
     */
    @Operation(summary = "获取文章详情", description = "根据ID获取文章详细信息")
    @GetMapping("/{id}")
    public R<Article> getArticleById(
            @Parameter(description = "文章ID") @PathVariable("id") Long id) {
        try {
            Article article = articleService.getArticleById(id);
            // 增加浏览量
            articleService.increaseViewCount(id);
            return R.success(article);
        } catch (Exception e) {
            return R.fail("获取文章失败: " + e.getMessage());
        }
    }
    
    /**
     * 搜索文章
     * 
     * @param keyword 搜索关键词
     * @param page 页码（从0开始）
     * @param size 每页大小
     * @return 文章列表
     */
    @Operation(summary = "搜索文章", description = "根据关键词搜索文章")
    @GetMapping("/search")
    public R<List<Article>> searchArticles(
            @Parameter(description = "搜索关键词") @RequestParam(value = "keyword", required = false) String keyword,
            @Parameter(description = "页码") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") int size) {
        try {
            List<Article> articles = articleService.searchArticles(keyword, page, size);
            return R.success(articles);
        } catch (IOException e) {
            return R.fail("搜索文章失败: " + e.getMessage());
        }
    }
    
    /**
     * 根据标签搜索文章
     * 
     * @param tag 标签
     * @param page 页码
     * @param size 每页大小
     * @return 文章列表
     */
    @Operation(summary = "按标签搜索文章", description = "根据标签筛选文章")
    @GetMapping("/search/tag")
    public R<List<Article>> searchByTag(
            @Parameter(description = "标签") @RequestParam("tag") String tag,
            @Parameter(description = "页码") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") int size) {
        try {
            List<Article> articles = articleService.searchByTag(tag, page, size);
            return R.success(articles);
        } catch (IOException e) {
            return R.fail("按标签搜索失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取热门文章
     * 
     * @param size 返回数量
     * @return 热门文章列表
     */
    @Operation(summary = "获取热门文章", description = "获取浏览量最高的文章")
    @GetMapping("/hot")
    public R<List<Article>> getHotArticles(
            @Parameter(description = "返回数量") @RequestParam(defaultValue = "10") int size) {
        try {
            List<Article> articles = articleService.getHotArticles(size);
            return R.success(articles);
        } catch (IOException e) {
            return R.fail("获取热门文章失败: " + e.getMessage());
        }
    }
    
    /**
     * 点赞文章
     * 
     * @param id 文章ID
     * @return 操作结果
     */
    @Operation(summary = "点赞文章", description = "给文章点赞")
    @PostMapping("/{id}/like")
    public R likeArticle(
            @Parameter(description = "文章ID") @PathVariable Long id) {
        try {
            articleService.likeArticle(id);
            return R.success("点赞成功");
        } catch (IOException e) {
            return R.fail("点赞失败: " + e.getMessage());
        }
    }
    
    /**
     * 取消点赞文章
     * 
     * @param id 文章ID
     * @return 操作结果
     */
    @Operation(summary = "取消点赞", description = "取消对文章的点赞")
    @DeleteMapping("/{id}/like")
    public R unlikeArticle(
            @Parameter(description = "文章ID") @PathVariable Long id) {
        try {
            articleService.unlikeArticle(id);
            return R.success("取消点赞成功");
        } catch (IOException e) {
            return R.fail("取消点赞失败: " + e.getMessage());
        }
    }
    
    /**
     * 收藏文章
     * 
     * @param id 文章ID
     * @return 操作结果
     */
    @Operation(summary = "收藏文章", description = "收藏指定文章")
    @PostMapping("/{id}/collect")
    public R collectArticle(
            @Parameter(description = "文章ID") @PathVariable Long id) {
        try {
            articleService.collectArticle(id);
            return R.success("收藏成功");
        } catch (IOException e) {
            return R.fail("收藏失败: " + e.getMessage());
        }
    }
}