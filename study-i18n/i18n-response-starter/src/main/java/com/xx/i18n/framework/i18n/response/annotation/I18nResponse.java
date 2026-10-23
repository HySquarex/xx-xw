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

    /**
     * 选择字段注解翻译，或直接翻译裸字符串及 CommonResult 的字符串 data。
     *
     * @return 响应翻译模式
     */
    Mode mode() default Mode.ANNOTATED_FIELDS;

    /**
     * 响应中待译文本的选择方式。
     */
    enum Mode {
        /**
         * 按 I18nField 注解收集文本，保持默认行为。
         */
        ANNOTATED_FIELDS,

        /**
         * 翻译裸字符串或 CommonResult 的字符串 data，其他数据类型保持原样。
         */
        DATA_TEXT
    }
}
