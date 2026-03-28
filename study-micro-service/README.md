# 基于 Spring Boot 3 + Nacos 的微服务系统

## 项目简介

这是一个基于 Spring Boot 3 和 Spring Cloud Alibaba 的微服务示例系统，包含以下核心组件：

- **Nacos**: 服务注册中心与配置中心（需外部部署）
- **OpenFeign**: 声明式 HTTP 客户端，用于服务间调用
- **Sentinel**: 流量控制、熔断降级
- **Seata**: 分布式事务解决方案
- **Gateway**: API 网关，统一入口

## 技术栈版本

- Java 21
- Spring Boot 3.2.0
- Spring Cloud 2023.0.0
- Spring Cloud Alibaba 2023.0.0.0-RC1
- MyBatis Plus 3.5.5
- Seata 1.7.0
- Nacos 2.3.0

## 项目结构

```
study-micro-service/
├── micro-common/          # 公共模块（工具类、统一响应等）
├── user-service/          # 用户服务（端口：8081）
├── order-service/         # 订单服务（端口：8082，集成 Seata）
└── gateway-service/       # API 网关服务（端口：9000）
```

## 环境要求

- JDK 21+
- Maven 3.6+
- MySQL 8.0+
- **Nacos Server 2.3.0** (需独立部署)
- Sentinel Dashboard 1.8.7 (可选)
- Seata Server 1.7.0 (可选)

## 快速开始

### 1. 数据库准备

创建以下数据库：

```sql
-- Nacos 配置数据库
CREATE DATABASE IF NOT EXISTS nacos_config DEFAULT CHARACTER SET utf8mb4;

-- 用户服务数据库
CREATE DATABASE IF NOT EXISTS user_service DEFAULT CHARACTER SET utf8mb4;

-- 订单服务数据库
CREATE DATABASE IF NOT EXISTS order_service DEFAULT CHARACTER SET utf8mb4;

-- Seata 分布式事务数据库
CREATE DATABASE IF NOT EXISTS seata_data DEFAULT CHARACTER SET utf8mb4;
```

#### 初始化 Nacos 数据库表

```sql
USE nacos_config;

-- 执行 Nacos 提供的建表脚本
-- 下载地址：https://github.com/alibaba/nacos/blob/develop/distribution/conf/mysql-schema.sql
```

#### 初始化 Seata 数据库表

```sql
USE seata_data;

-- 创建 undo_log 表（AT 事务模式必须）
CREATE TABLE IF NOT EXISTS `undo_log`
(
    `branch_id`     BIGINT       NOT NULL COMMENT 'branch transaction id',
    `xid`           VARCHAR(128) NOT NULL COMMENT 'global transaction id',
    `context`       VARCHAR(128) NOT NULL COMMENT 'undo_log context,such as serialization',
    `rollback_info` LONGBLOB     NOT NULL COMMENT 'rollback info',
    `log_status`    INT(11)      NOT NULL COMMENT '0:normal status,1:defense status',
    `log_created`   DATETIME(6)  NOT NULL COMMENT 'create datetime',
    `log_modified`  DATETIME(6)  NOT NULL COMMENT 'modify datetime',
    UNIQUE KEY `ux_undo_log` (`xid`, `branch_id`)
) ENGINE = InnoDB AUTO_INCREMENT = 1 DEFAULT CHARSET = utf8mb4 COMMENT ='AT transaction mode undo table';
```

#### 初始化用户服务数据库表

```sql
USE user_service;

CREATE TABLE `t_user`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    `username`    VARCHAR(50)  NOT NULL COMMENT '用户名',
    `password`    VARCHAR(100) NOT NULL COMMENT '密码（加密）',
    `nickname`    VARCHAR(50) DEFAULT NULL COMMENT '昵称',
    `email`       VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    `phone`       VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    `avatar`      VARCHAR(255) DEFAULT NULL COMMENT '头像 URL',
    `status`      TINYINT      DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT      DEFAULT 0 COMMENT '逻辑删除：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='用户表';
```

#### 初始化订单服务数据库表

```sql
USE order_service;

CREATE TABLE `t_order`
(
    `id`          BIGINT          NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    `order_no`    VARCHAR(50)     NOT NULL COMMENT '订单编号',
    `user_id`     BIGINT          NOT NULL COMMENT '用户 ID',
    `product_name` VARCHAR(100)   NOT NULL COMMENT '商品名称',
    `amount`      DECIMAL(10, 2)  NOT NULL COMMENT '订单金额',
    `status`      TINYINT         DEFAULT 0 COMMENT '订单状态：0-待支付，1-已支付，2-已发货，3-已完成，4-已取消',
    `remark`      VARCHAR(255) DEFAULT NULL COMMENT '备注',
    `create_time` DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT         DEFAULT 0 COMMENT '逻辑删除：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_user_id` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='订单表';

-- 添加 undo_log 表（Seata 需要）
CREATE TABLE IF NOT EXISTS `undo_log`
(
    `branch_id`     BIGINT       NOT NULL COMMENT 'branch transaction id',
    `xid`           VARCHAR(128) NOT NULL COMMENT 'global transaction id',
    `context`       VARCHAR(128) NOT NULL COMMENT 'undo_log context,such as serialization',
    `rollback_info` LONGBLOB     NOT NULL COMMENT 'rollback info',
    `log_status`    INT(11)      NOT NULL COMMENT '0:normal status,1:defense status',
    `log_created`   DATETIME(6)  NOT NULL COMMENT 'create datetime',
    `log_modified`  DATETIME(6)  NOT NULL COMMENT 'modify datetime',
    UNIQUE KEY `ux_undo_log` (`xid`, `branch_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='AT transaction mode undo table';
```

### 2. 启动中间件

#### 部署 Nacos Server

**方式一：使用 Docker 启动（推荐）**
```bash
docker run -d \
  --name nacos \
  -e MODE=standalone \
  -e SPRING_DATASOURCE_PLATFORM=mysql \
  -e MYSQL_SERVICE_HOST=localhost \
  -e MYSQL_SERVICE_PORT=3306 \
  -e MYSQL_SERVICE_DB_NAME=nacos_config \
  -e MYSQL_SERVICE_USER=root \
  -e MYSQL_SERVICE_PASSWORD=root \
  -p 8848:8848 \
  -p 9848:9848 \
  nacos/nacos-server:2.3.0

# 访问地址：http://localhost:8848/nacos
# 默认账号密码：nacos/nacos
```

**方式二：下载独立包启动**
```bash
# 下载地址：https://github.com/alibaba/nacos/releases
# 解压后进入目录
cd nacos/bin

# Linux/Mac
sh startup.sh -m standalone

# Windows
startup.cmd -m standalone

# 访问地址：http://localhost:8848/nacos
# 默认账号密码：nacos/nacos
```

**数据库初始化**:
```sql
-- 创建 Nacos 数据库
CREATE DATABASE IF NOT EXISTS nacos_config DEFAULT CHARACTER SET utf8mb4;

USE nacos_config;

-- 执行 Nacos 官方提供的建表脚本
-- 下载地址：https://github.com/alibaba/nacos/blob/develop/distribution/conf/mysql-schema.sql
```

#### 启动 Sentinel Dashboard（可选）

```bash
java -jar sentinel-dashboard-1.8.7.jar

# 访问地址：http://localhost:8080
# 默认账号密码：sentinel/sentinel
```

#### 启动 Seata Server（可选）

```bash
# 下载并配置 Seata Server
cd seata-server-1.7.0/bin
./seata-server.sh

# 或者使用 Docker 启动
docker run --name seata -p 8091:8091 seataio/seata-server:1.7.0
```

### 3. 启动微服务

按照以下顺序启动各个微服务：

```bash
cd user-service
mvn spring-boot:run

# 启动日志会显示：
# User Service 启动成功！
# 服务端口：8081
# Nacos 注册中心：localhost:8848
```

#### 3.2 启动订单服务

```bash
cd order-service
mvn spring-boot:run

# 启动日志会显示：
# Order Service 启动成功！
# 服务端口：8082
# Nacos 注册中心：localhost:8848
# Seata 事务协调器：localhost:8091
```

#### 3.3 启动网关服务

```bash
cd gateway-service
mvn spring-boot:run

# 启动日志会显示：
# Gateway Service 启动成功！
# 服务端口：9000
# Nacos 注册中心：localhost:8848
```

## 接口测试

### 1. 用户注册

```bash
curl -X POST http://localhost:9000/api/user/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "123456",
    "nickname": "测试用户",
    "email": "test@example.com",
    "phone": "13800138000"
  }'
```

响应示例：

```json
{
  "code": 200,
  "message": "注册成功",
  "data": {
    "id": 1,
    "username": "testuser",
    "nickname": "测试用户",
    "email": "test@example.com",
    "phone": "13800138000",
    "status": 1,
    "createTime": "2024-01-01T12:00:00"
  }
}
```

### 2. 查询用户

```bash
curl -X GET http://localhost:9000/api/user/1
```

### 3. 创建订单（带分布式事务）

```bash
curl -X POST http://localhost:9000/api/order/create \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1,
    "productName": "iPhone 15 Pro",
    "amount": 7999.00,
    "remark": "测试订单"
  }'
```

响应示例：

```json
{
  "code": 200,
  "message": "订单创建成功",
  "data": {
    "id": 1,
    "orderNo": "1234567890",
    "userId": 1,
    "username": "testuser",
    "productName": "iPhone 15 Pro",
    "amount": 7999.00,
    "status": 0,
    "remark": "测试订单",
    "createTime": "2024-01-01T12:00:00"
  }
}
```

### 4. 查询订单

```bash
curl -X GET http://localhost:9000/api/order/1
```

### 5. 健康检查

```bash
# 网关健康检查
curl http://localhost:9000/actuator/health

# 用户服务健康检查
curl http://localhost:8081/api/user/health

# 订单服务健康检查
curl http://localhost:8082/api/order/health
```

## 核心功能说明

### 1. 服务注册与发现（Nacos Discovery）

所有微服务启动时会自动注册到 Nacos，服务间可以通过服务名进行调用。

**配置示例**（application.yml）：

```yaml
spring:
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
```

### 2. 服务调用（OpenFeign）

订单服务通过 OpenFeign 调用用户服务：

```java
@FeignClient(name = "user-service", fallbackFactory = UserClientFallbackFactory.class)
public interface UserClient {
    @GetMapping("/api/user/{id}")
    Result<UserResponse> getUserById(@PathVariable("id") Long id);
}
```

**降级处理**：当用户服务不可用时，自动执行降级逻辑返回友好提示。

### 3. 分布式事务（Seata）

订单创建时使用 `@GlobalTransactional` 注解保证分布式事务：

```java
@Override
@GlobalTransactional  // Seata 全局事务注解
public OrderResponse createOrder(CreateOrderRequest request) {
    // 1. 调用用户服务验证用户
    UserResponse user = userClient.getUserById(request.getUserId()).getData();
    
    // 2. 保存订单
    this.save(order);
    
    // 如果失败，Seata 会自动回滚整个事务
}
```

### 4. 限流熔断（Sentinel）

网关层对每个服务配置了限流规则：

- 用户服务：每秒 20 个请求
- 订单服务：每秒 10 个请求

可以在 Sentinel Dashboard 查看实时监控和配置限流规则。

### 5. API 网关（Gateway）

网关提供以下功能：

- **路由转发**：根据路径将请求转发到对应的微服务
- **负载均衡**：通过 `lb://` 实现客户端负载均衡
- **跨域处理**：支持前端跨域访问
- **限流过滤**：集成 Sentinel 实现限流

## 配置说明

### 修改数据库连接

在各个服务的 `application.yml` 中修改数据库连接信息：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/your_database
    username: your_username
    password: your_password
```

### 修改 Nacos 地址

```yaml
spring:
  cloud:
    nacos:
      discovery:
        server-addr: your-nacos-host:8848
      config:
        server-addr: your-nacos-host:8848
```

### 修改 Sentinel 地址

```yaml
spring:
  cloud:
    sentinel:
      transport:
        dashboard: your-sentinel-host:8080
```

## 常见问题

### 1. 服务注册失败

- 检查 Nacos Server 是否启动
- 检查网络是否通畅
- 确认 `server-addr` 配置正确

### 2. Feign 调用失败

- 确认服务已在 Nacos 注册
- 检查服务名是否正确
- 确认接口路径和参数匹配

### 3. Seata 事务不生效

- 确认 Seata Server 已启动
- 检查 `seata` 配置中的 `tx-service-group`
- 确保数据库中有 `undo_log` 表

### 4. Gateway 无法转发请求

- 确认目标服务已注册到 Nacos
- 检查路由配置的路径匹配规则
- 查看 Gateway 日志定位问题

## 扩展建议

### 1. 添加认证授权

可以集成 Spring Security + JWT 实现认证授权：

- 在网关层统一鉴权
- 生成 JWT Token
- 微服务间传递 Token

### 2. 链路追踪

集成 SkyWalking 或 Zipkin 实现分布式链路追踪：

```xml
<dependency>
    <groupId>org.apache.skywalking</groupId>
    <artifactId>apm-toolkit-trace</artifactId>
</dependency>
```

### 3. 消息队列

集成 RocketMQ 或 Kafka 实现异步解耦：

- 订单创建后发送消息
- 其他服务监听消息进行处理

### 4. 定时任务

使用 XXL-JOB 或 Elastic-Job 实现分布式定时任务调度。

## 总结

本项目是一个完整的微服务入门示例，涵盖了：

✅ 服务注册与发现（Nacos）  
✅ 配置中心（Nacos Config）  
✅ 服务调用（OpenFeign）  
✅ 熔断降级（Sentinel）  
✅ 分布式事务（Seata）  
✅ API 网关（Spring Cloud Gateway）  
✅ 统一响应封装  
✅ 业务异常处理  
✅ 详细注释  

适合学习和实践 Spring Cloud Alibaba 微服务架构！

## 许可证

MIT License
