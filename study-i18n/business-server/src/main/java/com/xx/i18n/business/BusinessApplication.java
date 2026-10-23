package com.xx.i18n.business;

import com.xx.i18n.translation.api.TranslationApi;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 演示语言上下文与静态文案的业务服务。
 */
@SpringBootApplication
@EnableFeignClients(clients = TranslationApi.class)
public class BusinessApplication {

    /**
     * 启动当前 Spring Boot 示例服务。
     *
     * @param args 方法参数或启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(BusinessApplication.class, args);
    }
}
