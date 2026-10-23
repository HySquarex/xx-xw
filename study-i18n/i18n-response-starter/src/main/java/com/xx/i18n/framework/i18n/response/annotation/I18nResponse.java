package com.xx.i18n.framework.i18n.response.annotation;

import java.lang.annotation.*;

/**
 * 声明当前 Controller 类或方法启用响应字段翻译。
 */
@Documented
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface I18nResponse {

    /**
     * 指定翻译所属的业务场景，传递给翻译引擎。
     *
     * @return 业务场景名称
     */
    String scene() default "general";
}
