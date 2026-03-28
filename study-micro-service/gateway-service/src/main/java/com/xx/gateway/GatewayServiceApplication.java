package com.xx.gateway;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * API 网关服务启动类
 * <p>
 * 提供以下核心功能:
 * 1. 统一入口：所有请求通过网关转发到各个微服务
 * 2. 路由转发：根据路径规则将请求路由到对应的服务
 * 3. 负载均衡：通过集成 Ribbon 实现客户端负载均衡
 * 4. 限流熔断：集成 Sentinel 实现流量控制和熔断降级
 * 5. 跨域处理：统一处理 CORS 跨域请求
 * </p>
 *
 * @EnableDiscoveryClient: 启用服务发现功能，向 Nacos 注册服务
 */
@Slf4j
@SpringBootApplication
@EnableDiscoveryClient
public class GatewayServiceApplication {

    public static void main(String[] args) {
        try {
            SpringApplication.run(GatewayServiceApplication.class, args);
            System.out.println("========================================");
            System.out.println("Gateway Service 启动成功!");
            System.out.println("服务端口：9000");
            System.out.println("Nacos 注册中心：localhost:8848");
            System.out.println("网关访问地址：http://localhost:9000");
            System.out.println("========================================");
        } catch (Exception e) {
            log.error("Gateway Service 启动失败：{}", e.getMessage());
            if (e.getMessage() != null && e.getMessage().contains("Nacos")) {
                log.error("==================================================");
                log.error("错误原因：无法连接到 Nacos Server");
                log.error("解决方案:");
                log.error("1. 确保 Nacos Server 已启动：http://localhost:8848/nacos");
                log.error("2. 使用 Docker 启动 Nacos:");
                log.error("   docker run -d --name nacos -e MODE=standalone -p 8848:8848 nacos/nacos-server:2.3.0");
                log.error("3. 检查 bootstrap.yml 中的 Nacos 地址配置是否正确");
                log.error("==================================================");
            }
            System.exit(1);
        }
    }
}
