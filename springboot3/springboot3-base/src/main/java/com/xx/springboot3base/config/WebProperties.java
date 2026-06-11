package com.xx.springboot3base.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Web 配置属性类
 * 用于管理 API 路径前缀配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "web")
public class WebProperties {

    /**
     * 管理端 API 配置
     */
    private Api adminApi = new Api();

    /**
     * 用户端 API 配置
     */
    private Api appApi = new Api();

    /**
     * API 配置内部类
     */
    @Data
    public static class Api {
        /**
         * API 路径前缀
         * 例如: /admin-api, /app-api
         */
        private String prefix = "";

        /**
         * Controller 包路径匹配模式
         * 支持 Ant 风格的路径匹配，例如: com.xx.springboot3base.controller.admin.*
         */
        private String controller = "com.xx.springboot3base.controller.admin.*";
    }
}
