package com.xx.i18n.translation.controller;

import com.xx.i18n.common.CommonResult;
import com.xx.i18n.translation.api.dto.TranslationQueryRequest;
import com.xx.i18n.translation.api.dto.TranslationQueryResponse;
import com.xx.i18n.translation.dto.TranslationSaveRequest;
import com.xx.i18n.translation.service.TranslationService;
import com.xx.i18n.translation.service.CenterTranslationEngine;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 翻译中心接口；统一过滤器记录 HTTP 请求和响应。
 * 不启用响应翻译，保证人工录入的原文与译文按原样展示。
 */
@RestController
@RequestMapping("/translations")
public class TranslationController {

    private final TranslationService service;
    private final CenterTranslationEngine engine;

    /**
     * 创建翻译中心接口。
     *
     * @param service 译文业务服务
     * @param engine 补齐缺失译文的中心引擎
     */
    public TranslationController(TranslationService service, CenterTranslationEngine engine) {
        this.service = service;
        this.engine = engine;
    }

    /**
     * 录入译文；相同语言、场景和原文再次录入时更新译文。
     *
     * @param request 人工录入内容
     * @return 保存成功的原始内容
     */
    @PutMapping
    public CommonResult<TranslationSaveRequest> save(@Valid @RequestBody TranslationSaveRequest request) {
        return CommonResult.success(service.save(request));
    }

    /**
     * 批量查询已有译文，未命中的原文不出现在结果映射中。
     *
     * @param request 文本列表及语言、场景条件
     * @return 已录入的译文
     */
    @PostMapping("/query")
    public CommonResult<TranslationQueryResponse> query(@Valid @RequestBody TranslationQueryRequest request) {
        return CommonResult.success(service.query(request));
    }

    /**
     * 获取译文，并通过真实供应商补齐尚未录入的文本。
     *
     * @param request 文本列表及语言、场景条件
     * @return 已有及本次成功生成的译文
     */
    @PostMapping("/translate")
    public CommonResult<TranslationQueryResponse> translate(@Valid @RequestBody TranslationQueryRequest request) {
        return CommonResult.success(engine.translate(request));
    }

}
