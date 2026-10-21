package com.xx.i18n.framework.i18n.core;

import cn.hutool.core.util.StrUtil;
import org.springframework.http.HttpHeaders;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;

public class I18nLocaleUtils {

    public static final Locale ZH_CN = Locale.SIMPLIFIED_CHINESE;

    public static final Locale ZH_TW = Locale.TRADITIONAL_CHINESE;

    public static final Locale EN_US = Locale.US;

    /**
     * 创建 I18nLocaleUtils 实例。
     */
    private I18nLocaleUtils() {
    }

    /**
     * 将请求语言标识解析为支持的语言区域。
     *
     * @param customLanguage 自定义请求头中的语言标识
     * @param acceptLanguage Accept-Language 请求头的值
     * @return 匹配的语言区域，两种请求头均不支持时使用简体中文
     */
    public static Locale resolveLocale(String customLanguage, String acceptLanguage) {
        Locale locale = resolveLocale(customLanguage);
        if (locale != null) {
            return locale;
        }
        locale = resolveLocale(acceptLanguage);
        return locale != null ? locale : ZH_CN;
    }

    /**
     * 将请求语言标识解析为支持的语言区域。
     *
     * @param language 语言标识
     * @return 匹配的语言区域，不支持的语言返回 null
     */
    public static Locale resolveLocale(String language) {
        if (StrUtil.isBlank(language)) {
            return null;
        }
        String normalized = language.trim().replace('_', '-').toLowerCase(Locale.ROOT);
        if (normalized.contains(",")) {
            normalized = normalized.substring(0, normalized.indexOf(',')).trim();
        }
        if (normalized.startsWith("zh-tw") || normalized.startsWith("zh-hk") || normalized.startsWith("zh-mo")) {
            return ZH_TW;
        }
        if (normalized.startsWith("zh-cn") || normalized.startsWith("zh-sg") || normalized.equals("zh")) {
            return ZH_CN;
        }
        if (normalized.startsWith("en")) {
            return EN_US;
        }
        return null;
    }

    /**
     * 将请求语言标识解析为支持的语言区域。
     *
     * @param request 当前 HTTP 请求
     * @param customHeaderName 自定义语言请求头名称
     * @return 匹配的语言区域，两种请求头均不支持时使用简体中文
     */
    public static Locale resolveLocale(HttpServletRequest request, String customHeaderName) {
        return resolveLocale(request.getHeader(customHeaderName), request.getHeader(HttpHeaders.ACCEPT_LANGUAGE));
    }

    /**
     * 转换为 HTTP 使用的语言标签。
     *
     * @param locale 语言区域
     * @return en-US、zh-CN 或 zh-TW，未知值使用 zh-CN
     */
    public static String toLanguageTag(Locale locale) {
        if (locale == null) {
            return "zh-CN";
        }
        if (ZH_TW.equals(locale)) {
            return "zh-TW";
        }
        if (EN_US.equals(locale)) {
            return "en-US";
        }
        return "zh-CN";
    }

    /**
     * 转换为缓存和资源文件使用的语言码。
     *
     * @param locale 语言区域
     * @return en_US、zh_CN 或 zh_TW，未知值使用 zh_CN
     */
    public static String toLocaleCode(Locale locale) {
        if (locale == null) {
            return "zh_CN";
        }
        if (ZH_TW.equals(locale)) {
            return "zh_TW";
        }
        if (EN_US.equals(locale)) {
            return "en_US";
        }
        return "zh_CN";
    }
}
