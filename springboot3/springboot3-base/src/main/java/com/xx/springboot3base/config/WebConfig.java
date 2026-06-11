package com.xx.springboot3base.config;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.bind.annotation.RestController;import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 自动配置类
 * 根据 WebProperties 配置为不同模块的 Controller 添加路径前缀
 */
@Slf4j
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Resource
    private WebProperties webProperties;

    @Value("${spring.application.name}")
    private String applicationName;

    /**
     * 注册路径前缀规则。
     * 这里不会立即扫描 Controller；真正执行 Predicate 的时机是 RequestMappingHandlerMapping 注册 Handler Method 时。
     *
     * @param configurer PathMatchConfigurer 配置器
     */
    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurePathMatch(configurer, webProperties.getAdminApi());
        configurePathMatch(configurer, webProperties.getAppApi());
    }

    /**
     * 为指定 API 注册路径前缀规则。
     *
     * @param configurer PathMatchConfigurer 配置器
     * @param api API 配置对象，包含 URL 前缀和 Controller 包名匹配规则
     */
    private void configurePathMatch(PathMatchConfigurer configurer, WebProperties.Api api) {
        if (api.getPrefix() == null || api.getPrefix().isEmpty()) {
            return;
        }
        AntPathMatcher antPathMatcher = new AntPathMatcher(".");

        configurer.addPathPrefix(api.getPrefix(), clazz ->{
            log.info("注册路径前缀规则: {}", clazz);
            boolean matchResult = clazz.isAnnotationPresent(RestController.class)
                    && antPathMatcher.match(api.getController(), clazz.getPackage().getName());
            return matchResult;
            }

        );
    }
}
