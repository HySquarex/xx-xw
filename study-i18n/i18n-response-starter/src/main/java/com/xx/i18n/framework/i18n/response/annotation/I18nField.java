package com.xx.i18n.framework.i18n.response.annotation;

import java.lang.annotation.*;

/**
 * 声明可翻译的字符串字段或字符串列表；其他字段保持原值。
 */
@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface I18nField {
}
