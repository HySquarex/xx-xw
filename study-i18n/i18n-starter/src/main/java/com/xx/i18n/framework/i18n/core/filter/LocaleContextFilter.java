package com.xx.i18n.framework.i18n.core.filter;

import com.xx.i18n.framework.i18n.config.I18nProperties;
import com.xx.i18n.framework.i18n.core.I18nLocaleUtils;
import com.xx.i18n.framework.i18n.core.LocaleContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;

public class LocaleContextFilter extends OncePerRequestFilter {

    private final I18nProperties i18nProperties;

    /**
     * 创建 LocaleContextFilter 实例。
     *
     * @param i18nProperties i18n properties
     */
    public LocaleContextFilter(I18nProperties i18nProperties) {
        this.i18nProperties = i18nProperties;
    }

    /**
     * 处理当前 HTTP 请求并在结束时完成清理。
     *
     * @param request 请求参数
     * @param response 响应对象
     * @param filterChain 过滤器调用链
     * @throws ServletException 请求处理、转换或外部调用失败时抛出
     * @throws IOException 请求处理、转换或外部调用失败时抛出
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        Locale locale = I18nLocaleUtils.resolveLocale(request, i18nProperties.getLanguageHeader());
        LocaleContextHolder.setLocale(locale);
        org.springframework.context.i18n.LocaleContextHolder.setLocale(locale);
        response.setHeader(i18nProperties.getLanguageHeader(), I18nLocaleUtils.toLanguageTag(locale));
        try {
            filterChain.doFilter(request, response);
        } finally {
            LocaleContextHolder.clear();
            org.springframework.context.i18n.LocaleContextHolder.resetLocaleContext();
        }
    }
}
