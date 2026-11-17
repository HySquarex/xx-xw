package com.study.esnotes.comment;

import com.study.esnotes.auth.AuthService;
import com.study.esnotes.common.ApiResponse;
import com.study.esnotes.common.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CommentController {
    private final CommentService comments;
    private final AuthService users;

    /**
     * 创建评论接口。
     *
     * @param comments 评论服务
     * @param users 用户服务
     */
    public CommentController(CommentService comments, AuthService users) {
        this.comments = comments;
        this.users = users;
    }

    /**
     * 获取笔记顶层评论。
     *
     * @param id 笔记 ID
     * @param page 页码
     * @param size 每页数量
     * @return 顶层评论分页
     */
    @GetMapping("/api/notes/{id}/comments")
    public ApiResponse<PageResult<CommentService.Comment>> list(@PathVariable long id,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(comments.list(id, null, page, size));
    }

    /**
     * 获取一个楼层的回复。
     *
     * @param id 根评论 ID
     * @param page 页码
     * @param size 每页数量
     * @return 回复分页
     */
    @GetMapping("/api/comments/{id}/replies")
    public ApiResponse<PageResult<CommentService.Comment>> replies(@PathVariable long id,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(comments.replies(id, page, size));
    }

    /**
     * 根据最新评论状态定位楼层和回复分页。
     *
     * @param id 笔记 ID
     * @param commentId 评论 ID
     * @param size 分页大小
     * @return 楼层位置
     */
    @GetMapping("/api/notes/{id}/comments/{commentId}/location")
    public ApiResponse<CommentService.CommentLocation> locate(@PathVariable long id, @PathVariable long commentId,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(comments.locate(id, commentId, size));
    }

    /**
     * 创建评论或回复。
     *
     * @param id 笔记 ID
     * @param input 评论内容
     * @param authentication 当前认证
     * @return 新评论
     */
    @PostMapping("/api/notes/{id}/comments")
    public ApiResponse<CommentService.Comment> create(@PathVariable long id,
            @Valid @RequestBody CommentService.CommentInput input, Authentication authentication) {
        return ApiResponse.ok(comments.create(id, users.current(authentication), input));
    }

    /**
     * 删除自己的评论。
     *
     * @param id 评论 ID
     * @param authentication 当前认证
     * @return 成功响应
     */
    @DeleteMapping("/api/comments/{id}")
    public ApiResponse<Void> delete(@PathVariable long id, Authentication authentication) {
        comments.delete(id, users.current(authentication));
        return ApiResponse.ok(null);
    }
}
