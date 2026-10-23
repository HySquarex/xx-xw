package com.xx.i18n.framework.i18n.config;

import com.xx.i18n.framework.i18n.core.I18nLocaleUtils;
import com.xx.i18n.framework.i18n.core.MergedPropertiesMessageSource;
import com.xx.i18n.framework.i18n.core.filter.LocaleContextFilter;
import com.xx.i18n.framework.i18n.web.GlobalExceptionHandler;
import com.xx.i18n.framework.i18n.web.RequestResponseLogFilter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.context.MessageSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.condition.*;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.LocaleResolver;

/**
 * 注册多模块资源包、语言上下文、统一异常响应和 HTTP 日志。
 */
@AutoConfiguration(before = { MessageSourceAutoConfiguration.class, ValidationAutoConfiguration.class, WebMvcAutoConfiguration.class })
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(I18nProperties.class)
public class I18nAutoConfiguration {

    /**
     * 创建合并多个模块资源包的消息源。
     *
     * @return 处理得到的message source结果
     */
    @Bean
    @ConditionalOnMissingBean(name = "messageSource")
    public MessageSource messageSource() {
        MergedPropertiesMessageSource source = new MergedPropertiesMessageSource();
        source.addBasename("classpath*:i18n/global");
        source.addBasename("classpath*:i18n/errors");
        source.addBasename("classpath*:i18n/literal");
        source.addBasename("classpath*:i18n/validation");
        return source;
    }

    /**
     * 创建使用统一多语言资源的参数校验器。
     *
     * @param messageSource message source
     * @return 处理得到的validator结果
     */
    @Bean
    @ConditionalOnMissingBean
    public LocalValidatorFactoryBean validator(MessageSource messageSource) {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setValidationMessageSource(messageSource);
        return validator;
    }

    /**
     * 让 MVC 与 Bean Validation 使用和语言上下文一致的请求语言。
     * DispatcherServlet 会重建 Spring 的语言上下文，因此仅在 Filter 设置还不够。
     *
     * @param properties 语言头配置
     * @return 读取自定义语言头的 MVC 语言解析器
     */
    @Bean
    @ConditionalOnMissingBean(name = "localeResolver")
    public LocaleResolver localeResolver(I18nProperties properties) {
        return new org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver() {

            /**
             * 按项目统一规则解析请求语言。
             *
             * @param request 当前请求
             * @return 规范化的语言区域
             */
            @Override
            public java.util.Locale resolveLocale(jakarta.servlet.http.HttpServletRequest request) {
                return I18nLocaleUtils.resolveLocale(request, properties.getLanguageHeader());
            }
        };
    }

    /**
     * 注册语言上下文过滤器并设置执行顺序。
     *
     * @param properties 组件配置
     * @return 处理得到的locale context filter结果
     */
    @Bean
    public FilterRegistrationBean<LocaleContextFilter> localeContextFilter(I18nProperties properties) {
        FilterRegistrationBean<LocaleContextFilter> registration = new FilterRegistrationBean<>(new LocaleContextFilter(properties));
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 20);
        return registration;
    }



    /**
     * 注册统一 HTTP 请求与响应日志过滤器。这个过滤器和i18n关系不大啦
     *
     * @return 处理得到的request response log filter结果
     */
    @Bean
    public FilterRegistrationBean<RequestResponseLogFilter> requestResponseLogFilter() {
        FilterRegistrationBean<RequestResponseLogFilter> registration = new FilterRegistrationBean<>(new RequestResponseLogFilter());
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }

    /**
     * 注册按请求语言处理业务异常的响应处理器。
     *
     * @param source 源语言或消息资源
     * @return 处理得到的global exception handler结果
     */
    @Bean
    public GlobalExceptionHandler globalExceptionHandler(MessageSource source) {
        return new GlobalExceptionHandler(source);
    }

    /**
     * 只有应用引入 Feign 时才加载相关类型，普通 MVC 应用不需要 Feign 依赖。
     */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "feign.RequestInterceptor")
    static class FeignConfiguration {

        /**
         * 注册与原项目一致的语言透传拦截器。
         *
         * @return 从当前语言上下文生成请求头的拦截器
         */
        @Bean
        @ConditionalOnMissingBean(com.xx.i18n.framework.i18n.rpc.FeignLocaleInterceptor.class)
        public com.xx.i18n.framework.i18n.rpc.FeignLocaleInterceptor feignLocaleInterceptor() {
            return new com.xx.i18n.framework.i18n.rpc.FeignLocaleInterceptor();
        }
    }
}
