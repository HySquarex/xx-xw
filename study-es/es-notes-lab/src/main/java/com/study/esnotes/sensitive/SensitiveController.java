package com.study.esnotes.sensitive;

import com.study.esnotes.common.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/sensitive-words")
public class SensitiveController {
    private final SensitiveService service;

    /**
     * 创建词库管理接口。
     *
     * @param service 词库服务
     */
    public SensitiveController(SensitiveService service) {
        this.service = service;
    }

    /**
     * 查询全部规则。
     *
     * @return 规则列表
     */
    @GetMapping
    public ApiResponse<List<SensitiveService.Word>> list() {
        return ApiResponse.ok(service.list());
    }

    /**
     * 新增规则。
     *
     * @param input 规则内容
     * @return 加载状态
     */
    @PostMapping
    public ApiResponse<SensitiveService.RuntimeState> create(@Valid @RequestBody SensitiveService.WordInput input) {
        return ApiResponse.ok(service.save(null, input));
    }

    /**
     * 更新规则。
     *
     * @param id 规则 ID
     * @param input 规则内容
     * @return 加载状态
     */
    @PutMapping("/{id}")
    public ApiResponse<SensitiveService.RuntimeState> update(@PathVariable long id, @Valid @RequestBody SensitiveService.WordInput input) {
        return ApiResponse.ok(service.save(id, input));
    }

    /**
     * 删除规则。
     *
     * @param id 规则 ID
     * @return 加载状态
     */
    @DeleteMapping("/{id}")
    public ApiResponse<SensitiveService.RuntimeState> delete(@PathVariable long id) {
        return ApiResponse.ok(service.delete(id));
    }

    /**
     * 重新加载规则。
     *
     * @return 加载状态
     */
    @PostMapping("/reload")
    public ApiResponse<SensitiveService.RuntimeState> reload() {
        return ApiResponse.ok(service.reload());
    }

    /**
     * 获取内存词库信息。
     *
     * @return 当前状态
     */
    @GetMapping("/runtime")
    public ApiResponse<SensitiveService.RuntimeState> runtime() {
        return ApiResponse.ok(service.runtime());
    }

    /**
     * 试检测文本。
     *
     * @param input 待检测文本
     * @return 命中明细
     */
    @PostMapping("/check")
    public ApiResponse<List<SensitiveService.Match>> check(@Valid @RequestBody SensitiveService.TextInput input) {
        return ApiResponse.ok(service.check("text", input.text()));
    }
}
