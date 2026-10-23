package com.xx.i18n.business;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xx.i18n.common.CommonResult;
import com.xx.i18n.framework.i18n.core.LocaleContextHolder;
import com.xx.i18n.translation.api.TranslationApi;
import com.xx.i18n.translation.api.dto.TranslationQueryRequest;
import com.xx.i18n.translation.api.dto.TranslationQueryResponse;
import feign.FeignException;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 单独演示 Feign 通路；HTTP 日志由过滤器记录，这里记录远程调用的完整业务参数和结果。
 */
@Slf4j
@RestController
public class TranslationDemoController {
    private final TranslationApi translationApi;
    private final ObjectMapper mapper;
    private final MessageSource messages;

    /**
     * 创建远程翻译演示入口。
     *
     * @param translationApi Spring 注册的 Feign 客户端代理
     * @param mapper 远程调用日志使用的 JSON 序列化器
     * @param messages 远程调用失败时的本地错误文案
     */
    public TranslationDemoController(TranslationApi translationApi, ObjectMapper mapper, MessageSource messages) {
        this.translationApi = translationApi;
        this.mapper = mapper;
        this.messages = messages;
    }

    /**
     * 校验请求后调用翻译中心，不经过自动响应翻译。
     *
     * @param request 原文列表、语言方向和场景
     * @return 中心响应；连接、超时或下游 HTTP 错误时返回 502
     * @throws JsonProcessingException 业务请求或响应无法序列化为日志 JSON
     */
    @PostMapping("/demo/translation/remote")
    public ResponseEntity<CommonResult<TranslationQueryResponse>> translate(@Valid @RequestBody TranslationQueryRequest request)
            throws JsonProcessingException {
        log.info("Translation Feign request body={}", mapper.writeValueAsString(request));
        try {
            CommonResult<TranslationQueryResponse> response = translationApi.translate(request);
            log.info("Translation Feign response body={}", mapper.writeValueAsString(response));
            return ResponseEntity.ok(response);
        } catch (FeignException exception) {
            log.warn("Translation Feign failed status={} body={}", exception.status(), exception.contentUTF8());
            String message = messages.getMessage("error.translation.remote", null, LocaleContextHolder.getLocale());
            return ResponseEntity.status(502).body(CommonResult.error(502, message));
        }
    }
}
