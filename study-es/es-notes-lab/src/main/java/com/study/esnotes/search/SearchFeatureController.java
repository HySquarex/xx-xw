package com.study.esnotes.search;

import com.study.esnotes.auth.AuthService;
import com.study.esnotes.common.ApiResponse;
import com.study.esnotes.maintenance.IndexMaintenanceService;
import com.study.esnotes.pojo.entity.IndexRebuildEntity;
import com.study.esnotes.service.SearchCursorService;
import com.study.esnotes.service.SearchFeatures.*;
import com.study.esnotes.service.NoteSearch;
import com.study.esnotes.service.impl.SearchFeatureService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.io.IOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class SearchFeatureController {
    private final SearchFeatureService features;
    private final SearchCursorService cursors;
    private final SyncTaskProcessor tasks;
    private final IndexMaintenanceService maintenance;
    private final AuthService users;

    /**
     * 创建扩展搜索接口。
     *
     * @param features 搜索业务
     * @param cursors 连续浏览
     * @param tasks 任务消费和重试
     * @param maintenance 索引重建
     * @param users 当前用户
     */
    public SearchFeatureController(SearchFeatureService features, SearchCursorService cursors,
                                   SyncTaskProcessor tasks, IndexMaintenanceService maintenance, AuthService users) {
        this.features = features;
        this.cursors = cursors;
        this.tasks = tasks;
        this.maintenance = maintenance;
        this.users = users;
    }

    /**
     * 查询笔记相关推荐。
     *
     * @param id 笔记 ID
     * @param size 候选数量
     * @param authentication 当前认证，可空
     * @return 公开候选
     * @throws IOException ES 通信失败
     */
    @GetMapping("/api/notes/{id}/related")
    public ApiResponse<List<NoteSearch.SearchHit>> related(@PathVariable long id,
                                                           @RequestParam(defaultValue = "6") @Min(1) @Max(100) int size, Authentication authentication) throws IOException {
        return ApiResponse.ok(features.related(id, authentication == null ? null : users.current(authentication), size));
    }

    /**
     * 查询搜索输入建议，空输入返回空列表。
     *
     * @param prefix 输入内容
     * @return 标题建议
     * @throws IOException ES 通信失败
     */
    @GetMapping("/api/search/suggestions")
    public ApiResponse<List<String>> suggestions(@RequestParam(defaultValue = "") String prefix) throws IOException {
        return ApiResponse.ok(features.suggestions(prefix));
    }

    /**
     * 在一篇公开笔记内搜索评论。
     *
     * @param id 笔记 ID
     * @param keyword 非空关键词
     * @param page 页码
     * @param size 每页数量
     * @return 评论命中分页
     * @throws IOException ES 通信失败
     */
    @GetMapping("/api/notes/{id}/comments/search")
    public ApiResponse<CommentPage> comments(@PathVariable long id, @RequestParam @NotBlank String keyword,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) throws IOException {
        return ApiResponse.ok(features.comments(id, keyword, page, size));
    }

    /**
     * 获取最近 24 小时的安全热词。
     *
     * @return 热词及搜索次数
     * @throws IOException ES 通信失败
     */
    @GetMapping("/api/search/trending")
    public ApiResponse<List<TrendingTerm>> trending() throws IOException {
        return ApiResponse.ok(features.trending());
    }

    /**
     * 获取按 UTC 日期统计的运营数据，默认最近七天。
     *
     * @param from 包含的 UTC 起点，可空
     * @param to 不包含的 UTC 终点，可空
     * @return 搜索统计
     * @throws IOException ES 通信失败
     */
    @GetMapping("/api/admin/search-statistics")
    public ApiResponse<Statistics> statistics(@RequestParam(required = false) Instant from,
                                             @RequestParam(required = false) Instant to) throws IOException {
        Instant end = to == null ? Instant.now() : to;
        return ApiResponse.ok(features.statistics(from == null ? end.minus(7, ChronoUnit.DAYS) : from, end));
    }

    /**
     * 创建或继续搜索快照。
     *
     * @param input 搜索上下文和游标
     * @return 当前批与下一游标
     * @throws IOException ES 通信失败
     */
    @PostMapping("/api/search/notes/cursor")
    public ApiResponse<CursorPage> cursor(@Valid @RequestBody CursorInput input) throws IOException {
        return ApiResponse.ok(cursors.search(input));
    }

    /**
     * 主动关闭不再使用的搜索快照。
     *
     * @param token 服务端游标
     * @return 成功响应
     * @throws IOException ES 通信失败
     */
    @DeleteMapping("/api/search/notes/cursor/{token}")
    public ApiResponse<Void> close(@PathVariable String token) throws IOException {
        cursors.close(token);
        return ApiResponse.ok(null);
    }

    /**
     * 管理员手动消费小批待处理任务。
     *
     * @param size 本次最大任务数
     * @return 真实成功与失败数
     */
    @PostMapping("/api/admin/search-sync/run")
    public ApiResponse<SyncTaskProcessor.RunResult> run(@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.ok(tasks.process(size));
    }

    /**
     * 将失败任务重新入队。
     *
     * @param id 任务 ID
     * @return 成功响应
     */
    @PostMapping("/api/admin/search-sync/tasks/{id}/retry")
    public ApiResponse<Void> retry(@PathVariable long id) {
        tasks.retry(id);
        return ApiResponse.ok(null);
    }

    /**
     * 查询维护窗口进度。
     *
     * @return 维护阶段和目标版本
     */
    @GetMapping("/api/admin/search-indices/rebuild")
    public ApiResponse<IndexRebuildEntity> rebuild() {
        return ApiResponse.ok(maintenance.status());
    }

    /**
     * 执行维护步骤；ES 失败时不推进阶段。
     *
     * @param input 步骤与新版本前缀
     * @return 成功后的阶段
     * @throws IOException ES 通信失败
     */
    @PostMapping("/api/admin/search-indices/rebuild")
    public ApiResponse<IndexRebuildEntity> rebuild(@Valid @RequestBody RebuildInput input) throws IOException {
        return ApiResponse.ok(maintenance.execute(input.action(), input.version()));
    }

    public record RebuildInput(@NotBlank String action, String version) {
    }
}
