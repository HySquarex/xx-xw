package com.xx.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 网关日志配置
 * <p>
 * 可在 application.yml 中配置：
 * gateway:
 *   log:
 *     enabled: true
 *     detail-enabled: false
 * </p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "gateway.log")
public class GatewayLogProperties {
    
    /**
     * 是否启用基础日志（原始请求地址、路由地址、响应状态码等）
     * 默认: true
     */
    private boolean enabled = true;
    
    /**
     * 是否启用详细日志（包含请求体和响应体）
     * 注意：启用此选项会有性能影响，因为需要读取和缓存 Body
     * 默认: false
     */
    private boolean detailEnabled = false;
    
    /**
     * 日志中请求体的最大长度（字符数）
     * 默认: 500
     */
    private int maxBodyLength = 500;
    
    /**
     * 是否记录请求头
     * 默认: true
     */
    private boolean logHeaders = true;
    
    /**
     * 是否记录查询参数
     * 默认: true
     */
    private boolean logQueryParams = true;
}

