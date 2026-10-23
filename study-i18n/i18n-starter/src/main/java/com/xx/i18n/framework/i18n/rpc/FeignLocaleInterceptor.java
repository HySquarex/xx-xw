package com.xx.i18n.framework.i18n.rpc;

import com.xx.i18n.framework.i18n.core.I18nLocaleUtils;
import com.xx.i18n.framework.i18n.core.LocaleContextHolder;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.http.HttpHeaders;

/**
 * 与原项目一致，把当前请求的语言上下文传给下游服务。
 */
public class FeignLocaleInterceptor implements RequestInterceptor {

    /**
     * 用规范语言标签覆盖已有 Accept-Language，避免追加成多值头。
     *
     * @param template 本次 Feign HTTP 请求模板
     */
    @Override
    public void apply(RequestTemplate template) {
        template.removeHeader(HttpHeaders.ACCEPT_LANGUAGE);
        template.header(HttpHeaders.ACCEPT_LANGUAGE, I18nLocaleUtils.toLanguageTag(LocaleContextHolder.getLocale()));
    }
}
