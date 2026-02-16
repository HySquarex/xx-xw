package com.study.esproject.controller;

import com.study.esproject.pojo.Comment;
import com.study.esproject.service.CommentService;
import com.study.starter.common.web.base.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

/**
 * 评论控制器
 * 提供评论相关的RESTful API接口
 * 
 * @author hanyangyang
 * @since 2026/1/1
 */
@Tag(name = "评论管理", description = "评论的增删改查、点赞等相关接口")
@RestController
@RequestMapping("/api/comment")
public class CommentController {

    @Resource
    private CommentService commentService;

    /**
     * 发表评论
     * 
     * @param comment 评论对象
     * @return 操作结果
     */
    @Operation(summary = "发表评论", description = "创建新的评论")
    @PostMapping("/post")
    public R postComment(@RequestBody Comment comment) {
        try {
            commentService.postComment(comment);
            return R.success("评论发表成功");
        } catch (IOException e) {
            return R.fail("发表评论失败: " + e.getMessage());
        }
    }

    /**
     * 删除评论
     * 
     * @param id 评论ID
     * @return 操作结果
     */
    @Operation(summary = "删除评论", description = "删除指定评论")
    @DeleteMapping("/{id}")
    public R deleteComment(
            @Parameter(description = "评论ID") @PathVariable Long id) {
        try {
            commentService.deleteComment(id);
            return R.success("评论删除成功");
        } catch (IOException e) {
            return R.fail("删除评论失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取文章评论列表
     * 
     * @param articleId 文章ID
     * @param page 页码
     * @param size 每页大小
     * @return 评论列表
     */
    @Operation(summary = "获取文章评论", description = "获取指定文章的所有评论")
    @GetMapping("/article/{articleId}")
    public R<List<Comment>> getCommentsByArticleId(
            @Parameter(description = "文章ID") @PathVariable("articleId") Long articleId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") int size) {
        try {
            List<Comment> comments = commentService.getCommentsByArticleId(articleId, page, size);
            return R.success(comments);
        } catch (IOException e) {
            return R.fail("获取评论失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取顶级评论列表（带子评论）
     * 
     * @param articleId 文章ID
     * @param page 页码
     * @param size 每页大小
     * @return 顶级评论列表
     */
    @Operation(summary = "获取顶级评论", description = "获取文章的顶级评论及其子评论")
    @GetMapping("/article/{articleId}/top")
    public R<List<Comment>> getTopLevelComments(
            @Parameter(description = "文章ID") @PathVariable("articleId") Long articleId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") int size) {
        try {
            List<Comment> comments = commentService.getTopLevelComments(articleId, page, size);
            return R.success(comments);
        } catch (IOException e) {
            return R.fail("获取顶级评论失败: " + e.getMessage());
        }
    }
    
    /**
     * 点赞评论
     * 
     * @param id 评论ID
     * @return 操作结果
     */
    @Operation(summary = "点赞评论", description = "给评论点赞")
    @PostMapping("/{id}/like")
    public R likeComment(
            @Parameter(description = "评论ID") @PathVariable Long id) {
        try {
            commentService.likeComment(id);
            return R.success("点赞成功");
        } catch (IOException e) {
            return R.fail("点赞失败: " + e.getMessage());
        }
    }
    
    /**
     * 取消点赞评论
     * 
     * @param id 评论ID
     * @return 操作结果
     */
    @Operation(summary = "取消点赞评论", description = "取消对评论的点赞")
    @DeleteMapping("/{id}/like")
    public R unlikeComment(
            @Parameter(description = "评论ID") @PathVariable Long id) {
        try {
            commentService.unlikeComment(id);
            return R.success("取消点赞成功");
        } catch (IOException e) {
            return R.fail("取消点赞失败: " + e.getMessage());
        }
    }
}