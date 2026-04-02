package com.xx.order;

import org.apache.seata.spring.annotation.datasource.EnableAutoDataSourceProxy;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 订单服务启动类
 * <p>
 * 提供以下核心功能：
 * 1. 订单创建与管理
 * 2. 订单状态流转
 * 3. 通过 OpenFeign 调用用户服务
 * 4. 集成 Seata 实现分布式事务
 * </p>
 *
 * @EnableDiscoveryClient: 启用服务发现功能，向 Nacos 注册服务
 * @EnableFeignClients: 启用 OpenFeign 客户端，用于服务间调用
 * @MapperScan: 扫描 MyBatis Mapper 接口
 * @EnableAutoDataSourceProxy: 启用 Seata 数据源代理，支持分布式事务
 */
@SpringBootApplication(scanBasePackages = {"com.xx.order","com.xx.micro.common"})
@EnableDiscoveryClient
@EnableFeignClients
@MapperScan("com.xx.order.mapper")
@EnableAutoDataSourceProxy  // 启用 Seata 数据源代理
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
        System.out.println("========================================");
        System.out.println("Order Service 启动成功！");
        System.out.println("服务端口：8082");
        System.out.println("Nacos 注册中心：localhost:8848");
        System.out.println("Seata 事务协调器：localhost:8091");
        System.out.println("========================================");
    }
}
