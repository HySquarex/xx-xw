package com.study.esnotes.note;

import com.study.esnotes.auth.AuthService;
import com.study.esnotes.auth.CurrentUser;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NoteController {
    private final NoteService notes;
    private final AuthService users;

    /**
     * 创建笔记接口。
     *
     * @param notes 笔记服务
     * @param users 账号服务
     */
    public NoteController(NoteService notes, AuthService users) {
        this.notes = notes;
        this.users = users;
    }

    /**
     * 查询最新公开笔记。
     *
     * @param page 页码
     * @param size 每页数量，上限用于控制单次数据库响应大小
     * @return 最新笔记
     */
    @GetMapping("/api/notes")
    public ApiResponse<PageResult<Note>> list(@RequestParam(defaultValue = "1") @Min(1) int page,
                                             @RequestParam(defaultValue = "12") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(notes.list(null, page, size));
    }

    /**
     * 查询自己的笔记。
     *
     * @param authentication 当前认证
     * @param page 页码
     * @param size 每页数量
     * @return 自己的草稿和已发布笔记
     */
    @GetMapping("/api/me/notes")
    public ApiResponse<PageResult<Note>> mine(Authentication authentication,
                                             @RequestParam(defaultValue = "1") @Min(1) int page,
                                             @RequestParam(defaultValue = "12") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(notes.list(users.current(authentication).id(), page, size));
    }

    /**
     * 查询有权限读取的详情。
     *
     * @param id 笔记 ID
     * @param authentication 当前认证，访客为空
     * @return 笔记详情
     */
    @GetMapping("/api/notes/{id}")
    public ApiResponse<Note> detail(@PathVariable long id, Authentication authentication) {
        CurrentUser actor = null;
        if (authentication != null) {
            actor = users.current(authentication);
        }
        return ApiResponse.ok(notes.visible(id, actor));
    }

    /**
     * 创建草稿。
     *
     * @param input 笔记内容
     * @param authentication 当前认证
     * @return 草稿
     */
    @PostMapping("/api/notes")
    public ApiResponse<Note> create(@Valid @RequestBody NoteInput input, Authentication authentication) {
        return ApiResponse.ok(notes.create(users.current(authentication), input));
    }

    /**
     * 编辑自己的笔记。
     *
     * @param id 笔记 ID
     * @param input 新内容
     * @param authentication 当前认证
     * @return 更新后的笔记
     */
    @PutMapping("/api/notes/{id}")
    public ApiResponse<Note> update(@PathVariable long id, @Valid @RequestBody NoteInput input, Authentication authentication) {
        return ApiResponse.ok(notes.update(id, users.current(authentication), input));
    }

    /**
     * 发布自己的草稿。
     *
     * @param id 笔记 ID
     * @param authentication 当前认证
     * @return 已发布笔记
     */
    @PostMapping("/api/notes/{id}/publish")
    public ApiResponse<Note> publish(@PathVariable long id, Authentication authentication) {
        return ApiResponse.ok(notes.publish(id, users.current(authentication)));
    }

    /**
     * 删除自己的笔记。
     *
     * @param id 笔记 ID
     * @param authentication 当前认证
     * @return 成功响应
     */
    @DeleteMapping("/api/notes/{id}")
    public ApiResponse<Void> delete(@PathVariable long id, Authentication authentication) {
        notes.delete(id, users.current(authentication));
        return ApiResponse.ok(null);
    }
}
