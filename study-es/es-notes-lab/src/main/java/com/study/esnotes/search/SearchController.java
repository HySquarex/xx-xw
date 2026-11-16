package com.study.esnotes.search;

import com.study.esnotes.common.ApiResponse;
import jakarta.validation.Valid;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SearchController {
    private final NoteSearchService search;
    private final SyncTaskService tasks;

    /**
     * 创建搜索与任务查看接口。
     *
     * @param search 待完成的 ES 练习服务
     * @param tasks 事务任务服务
     */
    public SearchController(NoteSearchService search, SyncTaskService tasks) {
        this.search = search;
        this.tasks = tasks;
    }

    /**
     * 调用学习者实现的搜索逻辑。
     *
     * @param input 搜索条件
     * @return 搜索分页
     */
    @PostMapping("/api/search/notes")
    public ApiResponse<NoteSearchService.SearchPage> search(@Valid @RequestBody NoteSearchService.SearchInput input) throws IOException {
        return ApiResponse.ok(search.search(input));
    }

    /**
     * 查看已持久化的待同步任务。
     *
     * @return 最近任务
     */
    @GetMapping("/api/admin/search-sync/tasks")
    public ApiResponse<List<Map<String, Object>>> tasks() {
        return ApiResponse.ok(tasks.recent());
    }
}
