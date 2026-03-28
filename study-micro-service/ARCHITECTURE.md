# 微服务系统架构说明

## 一、系统架构图

```
┌─────────────────────────────────────────────────────────────┐
│                         客户端请求                            │
│                    (前端/移动端/第三方)                        │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                   Gateway Service (网关服务)                  │
│                      端口：9000                               │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  路由转发  │  负载均衡  │  限流熔断  │  跨域处理  │     │   │
│  └──────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
                              │
              ┌───────────────┴───────────────┐
              │                               │
              ▼                               ▼
┌─────────────────────────┐       ┌─────────────────────────┐
│    User Service         │       │    Order Service        │
│      (用户服务)          │       │      (订单服务)          │
│      端口：8081          │       │      端口：8082          │
│  ┌──────────────────┐   │       │  ┌──────────────────┐   │
│  │  用户注册        │   │       │  │  创建订单        │   │
│  │  用户登录        │   │       │  │  订单查询        │   │
│  │  信息管理        │   │       │  │  订单管理        │   │
│  └──────────────────┘   │       │  └──────────────────┘   │
│                         │       │                          │
│  ┌──────────────────┐   │       │  ┌──────────────────┐   │
│  │  MySQL 数据库     │   │       │  │  MySQL 数据库     │   │
│  │  user_service    │   │       │  │  order_service   │   │
│  └──────────────────┘   │       │  └──────────────────┘   │
└─────────────────────────┘       └─────────────────────────┘
              │                               │
              └───────────────┬───────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                    Nacos Server (外部部署)                    │
│                   端口：8848                                 │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  服务注册与发现  │  配置中心  │  命名服务  │            │   │
│  └──────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
                              │
              ┌───────────────┼───────────────┐
              │               │               │
              ▼               ▼               ▼
┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐
│ Sentinel Dashboard│  │  Seata Server  │  │   MySQL DB     │
│    端口：8080     │  │   端口：8091    │  │                │
│  (流量控制)       │  │ (分布式事务)    │  │  (数据持久化)   │
└─────────────────┘  └─────────────────┘  └─────────────────┘
```

## 二、技术栈详解

### 2.1 核心框架

| 组件 | 技术 | 版本 | 说明 |
|------|------|------|------|
| 基础框架 | Spring Boot | 3.2.0 | 快速开发框架 |
| 微服务框架 | Spring Cloud | 2023.0.0 | 微服务协调框架 |
| 微服务扩展 | Spring Cloud Alibaba | 2023.0.0.0-RC1 | Alibaba 微服务生态 |
| 开发语言 | Java | 21 | LTS 长期支持版本 |

### 2.2 中间件（需独立部署）

| 组件 | 技术 | 版本 | 作用 |
|------|------|------|------|
| 服务注册中心 | Nacos | 2.3.0 | 服务发现与配置管理（需独立部署） |
| 流量控制 | Sentinel | 1.8.7 | 限流、熔断、降级 |
| 分布式事务 | Seata | 1.7.0 | AT 模式分布式事务 |
| API 网关 | Spring Cloud Gateway | - | 统一入口、路由转发 |
| 数据库 | MySQL | 8.0+ | 关系型数据库 |
| ORM 框架 | MyBatis Plus | 3.5.5 | 简化数据库操作 |

## 三、模块职责

### 3.1 micro-common（公共模块）

**职责**: 提供所有微服务共用的基础类和工具类

**包含内容**:
- `Result<T>`: 统一 HTTP 响应封装
- `PageResult<T>`: 分页结果封装
- `BusinessException`: 业务异常类
- Hutool 工具库集成

**依赖关系**: 无业务依赖，被所有业务服务依赖

### 3.2 Nacos（外部依赖）

**说明**: Nacos Server 需独立部署，不在本项目中。

**职责**: 服务注册与配置管理中心

**核心功能**:
- 服务注册与发现
- 动态配置管理
- 服务健康检查
- DNS 服务

**特点**:
- 支持 AP/CP 模式切换
- 配置热更新
- 高可用集群部署

**部署方式**:
```bash
# Docker 部署（推荐）
docker run -d --name nacos -e MODE=standalone -p 8848:8848 nacos/nacos-server:2.3.0

# 访问地址：http://localhost:8848/nacos
# 账号密码：nacos/nacos
```

### 3.3 user-service（用户服务）

**职责**: 用户相关的业务逻辑

**核心功能**:
- 用户注册
- 用户登录（预留）
- 用户信息管理
- 用户认证（预留）

**数据库**: user_service

**接口示例**:
```
POST /api/user/register   # 用户注册
GET  /api/user/{id}       # 查询用户
GET  /api/user/health     # 健康检查
```

### 3.4 order-service（订单服务）

**职责**: 订单相关的业务逻辑

**核心功能**:
- 订单创建
- 订单查询
- 订单状态管理
- 分布式事务支持

**数据库**: order_service

**特性**:
- 使用 Seata 实现分布式事务
- 通过 OpenFeign 调用用户服务
- 集成 Sentinel 熔断降级

**接口示例**:
```
POST /api/order/create    # 创建订单
GET  /api/order/{id}      # 查询订单
GET  /api/order/health    # 健康检查
```

### 3.5 gateway-service（网关服务）

**职责**: 系统统一入口，负责请求路由和过滤

**核心功能**:
- 路由转发：根据路径规则转发到各微服务
- 负载均衡：客户端负载均衡（Ribbon）
- 限流熔断：集成 Sentinel 进行流量控制
- 跨域处理：统一 CORS 配置
- 权限校验：预留 JWT 认证

**路由规则**:
```
/api/user/**  →  lb://user-service   (用户服务)
/api/order/** →  lb://order-service  (订单服务)
```

**限流配置**:
- 用户服务：20 请求/秒
- 订单服务：10 请求/秒

## 四、通信机制

### 4.1 服务间调用（OpenFeign）

**调用链路**:
```
Order Service → UserClient (Feign 接口) 
             → User Service REST API
             → 返回 UserResponse
```

**特点**:
- 声明式 HTTP 客户端
- 支持负载均衡
- 自动重试机制
- 熔断降级处理

**示例代码**:
```java
@FeignClient(name = "user-service", fallbackFactory = UserClientFallbackFactory.class)
public interface UserClient {
    @GetMapping("/api/user/{id}")
    Result<UserResponse> getUserById(@PathVariable("id") Long id);
}
```

### 4.2 分布式事务（Seata AT 模式）

**事务流程**:
```
1. Order Service 创建订单 (标记为全局事务)
   ↓
2. 调用 User Service 验证用户
   ↓
3. 保存订单到数据库
   ↓
4. 如果失败 → Seata 自动回滚
   ↓
5. 如果成功 → 提交事务
```

**关键注解**:
```java
@GlobalTransactional  // 标识全局事务
@Transactional        // 本地事务
```

**undo_log 表**:
- 记录回滚信息
- AT 模式必须
- 自动管理

## 五、配置管理

### 5.1 配置层次

```
优先级从高到低:
1. 本地配置文件 (application-local.yml)
2. Nacos 配置中心 (动态配置)
3. 应用内部配置文件 (application.yml)
4. 默认配置
```

### 5.2 Nacos 配置示例

在 Nacos 控制台创建以下配置:

**配置 ID**: `common-config.yaml`
```yaml
# 通用配置
spring:
  jackson:
    date-format: yyyy-MM-dd HH:mm:ss
    time-zone: Asia/Shanghai
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 10MB
```

**配置 ID**: `user-service-sentinel`
```yaml
# Sentinel 限流规则
sentinel:
  flow:
    rules:
      - resource: POST:/api/user/register
        count: 100
        grade: 1
        limitApp: default
```

## 六、部署架构

### 6.1 开发环境

```
单机部署所有服务:
- Nacos Server (8848)
- User Service (8081)
- Order Service (8082)
- Gateway Service (9000)
- MySQL (3306)
```

### 6.2 生产环境（推荐）

```
高可用部署:
┌─────────────────┐
│   Nginx / SLB   │
└────────┬────────┘
         │
    ┌────┴────┐
    ▼         ▼
┌─────────┐ ┌─────────┐
│ Gateway │ │ Gateway │  (集群)
└─────────┘ └─────────┘
    │           │
    └─────┬─────┘
          │
    ┌─────┴─────┐
    ▼           ▼
┌─────────┐ ┌─────────┐
│  User   │ │  Order  │  (多实例)
└─────────┘ └─────────┘
          │
    ┌─────┴─────┐
    ▼           ▼
┌─────────────────────┐
│   Nacos Cluster     │  (3 节点)
└─────────────────────┘
```

## 七、监控与运维

### 7.1 Actuator 端点

每个服务都暴露了以下 Actuator 端点:

- `/actuator/health`: 健康检查
- `/actuator/info`: 应用信息
- `/actuator/metrics`: 性能指标

### 7.2 Sentinel 监控

访问 Sentinel Dashboard (`http://localhost:8080`) 查看:

- 实时 QPS
- 响应时间
- 异常次数
- 线程数

### 7.3 日志管理

日志文件位置:
```
logs/
├── nacos.log
├── user-service.log
├── order-service.log
└── gateway.log
```

日志级别:
- INFO: 一般信息
- DEBUG: 调试信息（开发环境）
- ERROR: 错误信息

## 八、安全设计

### 8.1 密码加密

当前使用 MD5 加密:
```java
user.setPassword(SecureUtil.md5(request.getPassword()));
```

**建议升级**: 生产环境使用 BCrypt:
```java
BCrypt.hashPassword(password)
```

### 8.2 JWT 认证（预留）

在网关层添加 JWT 认证过滤器:
```
请求 → Gateway 验证 Token → 转发到微服务
```

### 8.3 SQL 注入防护

MyBatis Plus 使用参数化查询，天然防 SQL 注入。

## 九、扩展方向

### 9.1 添加新服务

1. 创建新的 Maven 模块
2. 复制现有服务的 pom.xml 结构
3. 修改服务名称和端口
4. 在 Nacos 注册
5. 在 Gateway 配置路由

### 9.2 集成消息队列

添加 RocketMQ/Kafka:
```xml
<dependency>
    <groupId>org.apache.rocketmq</groupId>
    <artifactId>rocketmq-spring-boot-starter</artifactId>
</dependency>
```

**使用场景**:
- 订单创建后发送消息
- 异步通知其他服务
- 削峰填谷

### 9.3 分布式锁

使用 Redisson 实现分布式锁:
```java
RLock lock = redisson.getLock("order:" + orderId);
lock.lock();
try {
    // 业务逻辑
} finally {
    lock.unlock();
}
```

### 9.4 链路追踪

集成 SkyWalking:
```bash
java -javaagent:/path/to/skywalking-agent.jar \
     -Dskywalking.agent.service_name=user-service \
     -jar user-service.jar
```

## 十、最佳实践

### 10.1 数据库设计

- 每个服务独立数据库
- 表名加前缀区分 (t_user, t_order)
- 使用逻辑删除字段
- 添加 create_time/update_time

### 10.2 接口设计

- RESTful 风格
- 统一响应格式 (Result<T>)
- 使用 DTO 接收参数
- 使用 VO 返回数据
- 添加参数校验 (@Valid)

### 10.3 异常处理

- 业务异常抛出 BusinessException
- 全局异常处理器统一捕获
- 记录详细日志
- 返回友好错误提示

### 10.4 性能优化

- 数据库添加索引
- Redis 缓存热点数据
- Feign 连接池配置
- Gateway 开启压缩

---

**文档版本**: v1.0  
**最后更新**: 2024-01-01  
**维护者**: Study Group
