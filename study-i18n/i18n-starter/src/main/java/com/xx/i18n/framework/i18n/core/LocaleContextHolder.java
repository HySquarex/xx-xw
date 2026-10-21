package com.xx.i18n.framework.i18n.core;

import com.alibaba.ttl.TransmittableThreadLocal;
import java.util.Locale;

public class LocaleContextHolder {

    private static final ThreadLocal<Locale> LOCALE = new TransmittableThreadLocal<>();

    /**
     * 设置语言区域。
     *
     * @param locale 语言区域
     */
    public static void setLocale(Locale locale) {
        LOCALE.set(locale);
    }

    /**
     * 获取语言区域。
     *
     * @return 处理得到的get locale结果
     */
    public static Locale getLocale() {
        Locale locale = LOCALE.get();
        return locale != null ? locale : I18nLocaleUtils.ZH_CN;
    }

    /**
     * 清理当前线程的语言上下文。
     */
    public static void clear() {
        LOCALE.remove();
    }
}
