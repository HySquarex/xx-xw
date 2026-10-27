package com.xx.i18n.translation.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xx.i18n.common.CommonResult;
import com.xx.i18n.framework.i18n.core.I18nLocaleUtils;
import com.xx.i18n.framework.i18n.response.spi.TranslationEngine;
import com.xx.i18n.framework.i18n.response.spi.TranslationRequest;
import com.xx.i18n.framework.i18n.response.spi.TranslationResult;
import com.xx.i18n.translation.api.TranslationApi;
import com.xx.i18n.translation.api.dto.TranslationQueryRequest;
import com.xx.i18n.translation.api.dto.TranslationQueryResponse;
import feign.FeignException;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * 将响应翻译 SPI 适配到中心 Feign API，失败时不阻断原业务响应。
 */
@Slf4j
public class RemoteTranslationEngine implements TranslationEngine {
    private final TranslationApi translationApi;
    private final ObjectMapper mapper;

    /**
     * 创建远程翻译引擎。
     *
     * @param translationApi 翻译中心 Feign 客户端
     * @param mapper 远程业务参数与响应的日志序列化器
     */
    public RemoteTranslationEngine(TranslationApi translationApi, ObjectMapper mapper) {
        this.translationApi = translationApi;
        this.mapper = mapper;
    }

    /**
     * 转换语言码并查询中心，缺失译文由现有回填组件保留原文。
     *
     * @param request 收集器已去重的原文、语言方向和场景
     * @return 中心返回的哈希译文映射，调用失败或响应不可用时为空映射
     */
    @Override
    public TranslationResult translate(TranslationRequest request) {
        TranslationQueryRequest remoteRequest = new TranslationQueryRequest(request.texts(),
                I18nLocaleUtils.toLocaleCode(request.source()), I18nLocaleUtils.toLocaleCode(request.target()), request.scene());
        // shortcut: 当前同步调用并使用 Feign 超时，实际批量业务接入时再增加分批和整体耗时预算。
        try {
            log.info("准备调用翻译api进行翻译 body={}", mapper.writeValueAsString(remoteRequest));
            CommonResult<TranslationQueryResponse> response = translationApi.translate(remoteRequest);
            log.info("翻译api调用完成 body={}", mapper.writeValueAsString(response));
            if (response == null || response.getCode() != 0 || response.getData() == null
                    || response.getData().translations() == null) {
                log.warn("翻译api响应错误：{}", mapper.writeValueAsString(response));
                return new TranslationResult(Map.of());
            }
            return new TranslationResult(response.getData().translations());
        } catch (FeignException exception) {
            log.error("feign调用异常",exception);
            return new TranslationResult(Map.of());
        } catch (JsonProcessingException exception) {
            log.warn("json处理失败", exception);
            return new TranslationResult(Map.of());
        }
    }
}
