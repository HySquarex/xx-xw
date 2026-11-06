package com.xx.studydoris;

import com.xx.studydoris.config.HttpLogFilter;
import jakarta.servlet.DispatcherType;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;

/**
 * 通过 Maven profile 选择驱动的 Doris 查询示例。
 */
@SpringBootApplication
@MapperScan("com.xx.studydoris.mapper")
public class DorisApplication {

    /**
     * 启动示例服务。
     *
     * @param args Spring Boot 命令行参数
     */
    public static void main(String[] args) {
        SpringApplication.run(DorisApplication.class, args);
    }

    /**
     * 同时覆盖正常请求和容器错误响应，确保日志包含最终错误正文。
     *
     * @param filter 统一 HTTP 日志过滤器
     * @return 包含 REQUEST 和 ERROR 分派的过滤器注册
     */
    @Bean
    public FilterRegistrationBean<HttpLogFilter> httpLogRegistration(HttpLogFilter filter) {
        FilterRegistrationBean<HttpLogFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setDispatcherTypes(DispatcherType.REQUEST, DispatcherType.ERROR);
        return registration;
    }
}
