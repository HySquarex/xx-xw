package com.xx.user;

import org.apache.seata.spring.annotation.datasource.EnableAutoDataSourceProxy;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 用户服务启动类
 * <p>
 * 提供以下核心功能：
 * 1. 用户注册与登录
 * 2. 用户信息管理
 * 3. 用户认证与授权
 * 4. 通过 OpenFeign 调用其他微服务
 * </p>
 *
 * @EnableDiscoveryClient: 启用服务发现功能，向 Nacos 注册服务
 * @EnableFeignClients: 启用 OpenFeign 客户端，用于服务间调用
 * @MapperScan: 扫描 MyBatis Mapper 接口
 */
@SpringBootApplication(scanBasePackages = {"com.xx.user","com.xx.micro.common"})
@EnableDiscoveryClient
@EnableFeignClients
@MapperScan("com.xx.user.mapper")
@EnableAutoDataSourceProxy  // 启用 Seata 数据源代理
public class UserServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
        System.out.println("========================================");
        System.out.println("User Service 启动成功！");
        System.out.println("服务端口：8081");
        System.out.println("Nacos 注册中心：localhost:8848");
        System.out.println("========================================");
    }
}
