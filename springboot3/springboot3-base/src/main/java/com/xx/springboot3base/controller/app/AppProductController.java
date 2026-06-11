package com.xx.springboot3base.controller.app;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端测试 Controller
 * 根据配置，访问路径会自动添加 app-api 前缀
 * 例如: /app-api/product/list
 */
@RestController
public class AppProductController {

    /**
     * 获取产品列表
     * 实际访问路径: /app-api/product/list (假设配置了 prefix=/app-api)
     * 
     * @return 产品列表消息
     */
    @GetMapping("/product/list")
    public String list() {
        return "App Product List";
    }

    /**
     * 获取产品详情
     * 实际访问路径: /app-api/product/detail
     * 
     * @return 产品详情消息
     */
    @GetMapping("/product/detail")
    public String detail() {
        return "App Product Detail";
    }
}
