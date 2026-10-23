package com.xx.i18n.translation.api;

import com.xx.i18n.common.CommonResult;
import com.xx.i18n.translation.api.dto.TranslationQueryRequest;
import com.xx.i18n.translation.api.dto.TranslationQueryResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 翻译中心的远程调用契约；调用方通过 EnableFeignClients 注册代理。
 */
@FeignClient(name = "translation-center")
public interface TranslationApi {

    /**
     * 读取已有译文并通过中心供应商补齐缺失项。
     *
     * @param request 原文集合、语言方向和业务场景
     * @return 原文哈希到可用译文的统一响应，未成功的项省略
     */
    @PostMapping("/translations/translate")
    CommonResult<TranslationQueryResponse> translate(@RequestBody TranslationQueryRequest request);
}
