package com.study.esnotes.search;

import com.study.esnotes.common.ApiResponse;
import com.study.esnotes.service.NoteSearch;
import com.study.esnotes.service.SyncTaskService;
import com.study.esnotes.service.impl.NoteSearchService;
import com.study.esnotes.service.impl.SearchFeatureService;
import com.study.esnotes.service.impl.SpringDataNoteSearchService;
import jakarta.validation.Valid;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SearchController {
    private final NoteSearch search;
    private final SyncTaskService tasks;
    private final SearchFeatureService features;

    /**
     * 创建搜索与任务查看接口。
     *
     * @param nativeSearch 原生客户端搜索实现
     * @param springDataSearch Spring Data 搜索实现
     * @param tasks 事务任务服务
     * @param features 搜索事件编排
     * @param implementation 配置选择的搜索实现：native 或 spring-data
     */
    public SearchController(NoteSearchService nativeSearch, SpringDataNoteSearchService springDataSearch,
                            SyncTaskService tasks, SearchFeatureService features,
                            @Value("${app.search.implementation:native}") String implementation) {
        this.search = switch (implementation) {
            case "native" -> nativeSearch;
            case "spring-data" -> springDataSearch;
            default -> throw new IllegalArgumentException("app.search.implementation 只支持 native 或 spring-data");
        };
        this.tasks = tasks;
        this.features = features;
    }

    /**
     * 调用配置指定的搜索实现。
     *
     * @param input 搜索条件
     * @return 搜索分页
     * @throws IOException 搜索请求或响应序列化失败
     */
    @PostMapping("/api/search/notes")
    public ApiResponse<NoteSearch.SearchPage> search(@Valid @RequestBody NoteSearch.SearchInput input) throws IOException {
        NoteSearch.SearchPage result = search.search(input);
        features.record(input, result.total(), result.totalRelation());
        return ApiResponse.ok(result);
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
