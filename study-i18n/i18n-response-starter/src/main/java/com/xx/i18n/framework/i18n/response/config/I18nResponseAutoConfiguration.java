package com.xx.i18n.framework.i18n.response.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xx.i18n.framework.i18n.config.I18nAutoConfiguration;
import com.xx.i18n.framework.i18n.response.core.ResponseTranslator;
import com.xx.i18n.framework.i18n.response.spi.TranslationEngine;
import com.xx.i18n.framework.i18n.response.web.I18nResponseBodyAdvice;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * 装配响应翻译链路；接入方提供 TranslationEngine Bean。
 */
@AutoConfiguration(after = {I18nAutoConfiguration.class, JacksonAutoConfiguration.class})
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class I18nResponseAutoConfiguration {

    /**
     * 创建与具体翻译来源解耦的响应翻译器。
     *
     * @param mapper JSON 映射器
     * @param engine 接入方提供的翻译引擎
     * @return 响应翻译器
     */
    @Bean
    public ResponseTranslator responseTranslator(ObjectMapper mapper, TranslationEngine engine) {
        return new ResponseTranslator(mapper, engine);
    }

    /**
     * 注册 Jackson 写出响应前执行的翻译 Advice。
     *
     * @param translator 响应翻译器
     * @param mapper JSON 映射器
     * @return 响应翻译 Advice
     */
    @Bean
    public I18nResponseBodyAdvice i18nResponseBodyAdvice(ResponseTranslator translator, ObjectMapper mapper) {
        return new I18nResponseBodyAdvice(translator, mapper);
    }
}
