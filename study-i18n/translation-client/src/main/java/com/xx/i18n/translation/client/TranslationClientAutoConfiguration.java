package com.xx.i18n.translation.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xx.i18n.framework.i18n.response.config.I18nResponseAutoConfiguration;
import com.xx.i18n.framework.i18n.response.spi.TranslationEngine;
import com.xx.i18n.translation.api.TranslationApi;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

/**
 * 为引入客户端模块的业务应用注册中心代理和默认远程翻译引擎。
 */
@AutoConfiguration(before = I18nResponseAutoConfiguration.class)
@EnableFeignClients(clients = TranslationApi.class)
public class TranslationClientAutoConfiguration {

    /**
     * 在业务未自行提供引擎时使用中心远程翻译。
     *
     * @param translationApi 中心 Feign 代理
     * @param mapper 业务 JSON 映射器
     * @return 接入响应翻译 SPI 的远程引擎
     */
    @Bean
    @ConditionalOnMissingBean(TranslationEngine.class)
    public TranslationEngine remoteTranslationEngine(TranslationApi translationApi, ObjectMapper mapper) {
        return new RemoteTranslationEngine(translationApi, mapper);
    }
}
