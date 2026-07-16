package com.xx.springboot3base.controller;

import com.xx.springboot3base.service.RefreshableService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 测试 Controller
 * 用于演示路径前缀配置效果
 */
@RestController
public class TestController {

    @Autowired
    private RefreshableService refreshableService;

    @GetMapping("/refresh")
    public String getRefreshableMessage() {
        return refreshableService.getMessage();
    }

    /**
     * 测试接口 - hello
     * 实际访问路径: /api/v1/hello
     * 
     * @return 欢迎消息
     */
    @GetMapping("/hello")
    public String hello() {
        return "Hello from Spring Boot 3!";
    }
    

    /**
     * 测试接口 - test
     * 实际访问路径: /api/v1/test
     * 
     * @return 测试消息
     */
    @GetMapping("/test")
    public String test() {
        return "Test endpoint";
    }

    /**
     * 测试接口 - info
     * 实际访问路径: /api/v1/info
     * 
     * @return 应用信息
     */
    @GetMapping("/info")
    public String info() {
        return "Spring Boot 3 Base Application";
    }
}
