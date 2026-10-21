package com.xx.i18n.framework.i18n.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 请求语言头配置。
 */
@Data
@ConfigurationProperties("study.i18n")
public class I18nProperties {

    private String languageHeader = "X-Language";
}
