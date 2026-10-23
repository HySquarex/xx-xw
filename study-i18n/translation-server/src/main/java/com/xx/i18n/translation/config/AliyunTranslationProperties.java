package com.xx.i18n.translation.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

/**
 * 阿里云通用翻译配置；不生成包含密钥的 toString 方法。
 */
@Getter
@Setter
@Validated
@Component
@ConfigurationProperties(prefix = "study.translation.aliyun")
public class AliyunTranslationProperties {
    private boolean enabled;
    private String accessKeyId;
    private String accessKeySecret;
    @NotBlank
    private String endpoint = "mt.cn-hangzhou.aliyuncs.com";
    @Min(1)
    private int connectTimeoutMillis = 300;
    @Min(1)
    private int readTimeoutMillis = 1200;
    @Min(1)
    private int maxAttempts = 3;
    @Min(0)
    private long retryIntervalMillis = 300;

    /**
     * 启用真实供应商时要求同时配置凭据。
     *
     * @return 未启用或两个凭据都已填写时为 true
     */
    @AssertTrue(message = "启用阿里云翻译时必须配置 access-key-id 和 access-key-secret")
    public boolean isCredentialsConfigured() {
        return !enabled || StringUtils.hasText(accessKeyId) && StringUtils.hasText(accessKeySecret);
    }
}
