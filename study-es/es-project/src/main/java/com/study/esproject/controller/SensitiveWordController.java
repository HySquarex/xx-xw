package com.study.esproject.controller;

import com.study.esproject.pojo.SensitiveWord;
import com.study.esproject.service.SensitiveWordEsService;
import com.study.esproject.service.SensitiveWordFilterService;
import com.study.starter.common.web.base.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 敏感词管理控制器
 * 提供敏感词的增删改查、页面维护等接口
 * 
 * @author hanyangyang
 * @since 2026/1/1
 */
@Tag(name = "敏感词管理", description = "敏感词的增删改查、页面维护等接口")
@RestController
@RequestMapping("/api/sensitive-word")
public class SensitiveWordController {

    @Resource
    private SensitiveWordEsService sensitiveWordEsService;
    
    @Resource
    private SensitiveWordFilterService sensitiveWordFilterService;

    /**
     * 添加敏感词
     * 
     * @param sensitiveWord 敏感词对象
     * @return 操作结果
     */
    @Operation(summary = "添加敏感词", description = "添加新的敏感词到系统中")
    @PostMapping("/add")
    public R addSensitiveWord(@RequestBody SensitiveWord sensitiveWord) {
        try {
            sensitiveWordEsService.addSensitiveWord(sensitiveWord);
            // 重新加载敏感词缓存
            sensitiveWordFilterService.reloadSensitiveWords();
            return R.success("敏感词添加成功");
        } catch (Exception e) {
            return R.fail("添加敏感词失败: " + e.getMessage());
        }
    }

    /**
     * 更新敏感词
     * 
     * @param sensitiveWord 敏感词对象
     * @return 操作结果
     */
    @Operation(summary = "更新敏感词", description = "修改已有敏感词信息")
    @PutMapping("/update")
    public R updateSensitiveWord(@RequestBody SensitiveWord sensitiveWord) {
        try {
            sensitiveWordEsService.updateSensitiveWord(sensitiveWord);
            // 重新加载敏感词缓存
            sensitiveWordFilterService.reloadSensitiveWords();
            return R.success("敏感词更新成功");
        } catch (Exception e) {
            return R.fail("更新敏感词失败: " + e.getMessage());
        }
    }

    /**
     * 删除敏感词
     * 
     * @param id 敏感词ID
     * @return 操作结果
     */
    @Operation(summary = "删除敏感词", description = "删除指定的敏感词")
    @DeleteMapping("/delete/{id}")
    public R deleteSensitiveWord(
            @Parameter(description = "敏感词ID") @PathVariable Long id) {
        try {
            sensitiveWordEsService.deleteSensitiveWord(id);
            // 重新加载敏感词缓存
            sensitiveWordFilterService.reloadSensitiveWords();
            return R.success("敏感词删除成功");
        } catch (Exception e) {
            return R.fail("删除敏感词失败: " + e.getMessage());
        }
    }

    /**
     * 获取敏感词详情
     * 
     * @param id 敏感词ID
     * @return 敏感词详情
     */
    @Operation(summary = "获取敏感词详情", description = "根据ID获取敏感词详细信息")
    @GetMapping("/detail/{id}")
    public R<SensitiveWord> getSensitiveWordDetail(
            @Parameter(description = "敏感词ID") @PathVariable Long id) {
        try {
            SensitiveWord sensitiveWord = sensitiveWordEsService.getSensitiveWordById(id);
            return R.success(sensitiveWord);
        } catch (Exception e) {
            return R.fail("获取敏感词详情失败: " + e.getMessage());
        }
    }

    /**
     * 分页查询敏感词列表
     * 
     * @param keyword 搜索关键词
     * @param type 敏感词类型
     * @param status 状态
     * @param page 页码
     * @param size 每页大小
     * @return 敏感词列表
     */
    @Operation(summary = "查询敏感词列表", description = "分页查询敏感词，支持关键词、类型、状态筛选")
    @GetMapping("/list")
    public R<List<SensitiveWord>> getSensitiveWordList(
            @Parameter(description = "搜索关键词") @RequestParam(value = "keyword", required = false) String keyword,
            @Parameter(description = "敏感词类型") @RequestParam(value = "type", required = false) String type,
            @Parameter(description = "状态") @RequestParam(value = "status", required = false) String status,
            @Parameter(description = "页码") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") int size) {
        try {
            List<SensitiveWord> words = sensitiveWordEsService.searchSensitiveWords(keyword, type, status, page, size);
            return R.success(words);
        } catch (Exception e) {
            return R.fail("查询敏感词列表失败: " + e.getMessage());
        }
    }

    /**
     * 批量导入敏感词
     * 
     * @param words 敏感词列表
     * @return 操作结果
     */
    @Operation(summary = "批量导入敏感词", description = "批量导入敏感词数据")
    @PostMapping("/batch-import")
    public R batchImportSensitiveWords(@RequestBody List<SensitiveWord> words) {
        try {
            sensitiveWordEsService.batchImportSensitiveWords(words);
            // 重新加载敏感词缓存
            sensitiveWordFilterService.reloadSensitiveWords();
            return R.success("批量导入敏感词成功，共导入 " + words.size() + " 条记录");
        } catch (Exception e) {
            return R.fail("批量导入敏感词失败: " + e.getMessage());
        }
    }

    /**
     * 重新加载敏感词缓存
     * 
     * @return 操作结果
     */
    @Operation(summary = "重新加载缓存", description = "当敏感词数据发生变化后，重新加载系统缓存")
    @PostMapping("/reload-cache")
    public R reloadCache() {
        try {
            sensitiveWordFilterService.reloadSensitiveWords();
            return R.success("缓存重新加载成功");
        } catch (Exception e) {
            return R.fail("重新加载缓存失败: " + e.getMessage());
        }
    }

    /**
     * 获取敏感词统计信息
     * 
     * @return 统计信息
     */
    @Operation(summary = "获取统计信息", description = "获取敏感词库的统计信息")
    @GetMapping("/statistics")
    public R<Map<String, Object>> getStatistics() {
        try {
            Map<String, Object> statistics = sensitiveWordFilterService.getStatistics();
            return R.success(statistics);
        } catch (Exception e) {
            return R.fail("获取统计信息失败: " + e.getMessage());
        }
    }

    /**
     * 内容检测接口（供前端调用）
     * 
     * @param text 待检测文本
     * @return 检测结果
     */
    @Operation(summary = "内容敏感词检测", description = "检测文本是否包含敏感词")
    @PostMapping("/content-check")
    public R<Map<String, Object>> checkContent(
            @Parameter(description = "待检测文本") @RequestParam("text") String text) {
        try {
            Map<String, Object> result = new java.util.HashMap<>();
            
            boolean contains = sensitiveWordFilterService.containsSensitiveWord(text);
            result.put("containsSensitiveWord", contains);
            
            if (contains) {
                List<SensitiveWordFilterService.SensitiveWordMatch> matches = 
                        sensitiveWordFilterService.findSensitiveWords(text);
                result.put("matches", matches);
                result.put("filteredText", sensitiveWordFilterService.filterSensitiveWords(text));
            } else {
                result.put("filteredText", text);
            }
            
            return R.success(result);
        } catch (Exception e) {
            return R.fail("内容检测失败: " + e.getMessage());
        }
    }
}