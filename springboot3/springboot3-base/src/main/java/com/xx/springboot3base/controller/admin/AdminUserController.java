package com.xx.springboot3base.controller.admin;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端测试 Controller
 * 根据配置，访问路径会自动添加 admin-api 前缀
 * 例如: /admin-api/user/list
 */
@RestController
public class AdminUserController {

    /**
     * 获取用户列表
     * 实际访问路径: /admin-api/user/list (假设配置了 prefix=/admin-api)
     * 
     * @return 用户列表消息
     */
    @GetMapping("/user/list")
    public String list() {
        return "Admin User List";
    }

    /**
     * 获取用户详情
     * 实际访问路径: /admin-api/user/detail
     * 
     * @return 用户详情消息
     */
    @GetMapping("/user/detail")
    public String detail() {
        return "Admin User Detail";
    }
}
