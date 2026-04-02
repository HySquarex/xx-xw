# 网关请求日志实现指南

## 功能概述

网关中实现了两层级别的请求日志记录：

### 1. 基础日志（GatewayLogFilter）
记录以下信息：
- ✅ 原始请求地址（完整 URL）
- ✅ 请求方法（GET、POST 等）
- ✅ 查询参数
- ✅ 请求头（Content-Type、User-Agent、Authorization 等）
- ✅ 路由之后的地址（目标服务地址）
- ✅ 响应状态码
- ✅ 响应头
- ✅ 处理耗时

### 2. 详细日志（GatewayDetailLogFilter）
在基础日志基础上，额外记录：
- ✅ 请求体（JSON 格式，可配置最大长度）
- ✅ 响应体大小
- ✅ 唯一的请求 ID（便于追踪）

## 配置说明

### 启用/禁用日志

在 `application.yml` 中配置：

```yaml
gateway:
  log:
    # 启用基础日志（默认 true）
    enabled: true
    # 启用详细日志，包含请求体和响应体（默认 false，因为会有性能影响）
    detail-enabled: false
    # 日志中记录的最大请求/响应体长度（字符数）
    max-body-length: 500
    # 是否记录请求头
    log-headers: true
    # 是否记录查询参数
    log-query-params: true
```

### 日志级别

在 `application.yml` 中配置日志级别：

```yaml
logging:
  level:
    # 网关日志过滤器
    com.xx.gateway.filter: INFO  # 基础、详细日志都会输出
```

## 日志输出示例

### 基础日志输出

```
========== [网关请求开始] ==========
请求时间: 2026-04-02 10:30:45.123
原始请求地址: POST http://localhost:9000/api/user/1
请求查询参数: {}
请求头: Content-Type=application/json; User-Agent=postman/...
路由之后的地址: http://localhost:8081/api/user/1
响应状态码: 200
响应头: Content-Type=application/json; Content-Length=256
处理耗时: 45 ms
========== [网关请求结束] ==========
```

### 详细日志输出

```
========== [网关详细请求 - 1680000645123-8765] ==========
时间: 2026-04-02 10:30:45.123
请求方法: POST
原始请求地址: http://localhost:9000/api/user
请求查询参数: 无
请求头 Content-Type: application/json
请求体: {"name":"张三","email":"zhangsan@example.com"}
User-Agent: PostmanRuntime/7.32.1

========== [网关详细响应 - 1680000645123-8765] ==========
响应状态码: 200
响应头 Content-Type: application/json
响应体大小: 256 bytes
处理耗时: 45 ms
========== [详细日志结束 - 1680000645123-8765] ==========
```

## 代码位置

### 文件结构

```
gateway-service/
├── src/main/java/com/xx/gateway/
│   ├── filter/
│   │   ├── GatewayLogFilter.java              # 基础日志过滤器
│   │   └── GatewayDetailLogFilter.java        # 详细日志过滤器
│   ├── config/
│   │   └── GatewayLogProperties.java          # 日志配置属性
│   └── GatewayServiceApplication.java         # 启动类
└── src/main/resources/
    └── application.yml                        # 配置文件
```

### 核心类说明

#### 1. GatewayLogFilter（基础日志过滤器）

- **文件**: `gateway-service/src/main/java/com/xx/gateway/filter/GatewayLogFilter.java`
- **功能**: 记录原始请求、路由地址、响应信息
- **实现**: 实现 `GlobalFilter` 接口
- **优先级**: 0（较高优先级）

```java
@Component
public class GatewayLogFilter implements GlobalFilter, Ordered {
    // 在请求前后记录日志
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 1. 记录请求信息
        // 2. 调用下一个过滤器
        // 3. 记录响应信息
    }
    
    @Override
    public int getOrder() {
        return 0;  // 优先级
    }
}
```

#### 2. GatewayDetailLogFilter（详细日志过滤器）

- **文件**: `gateway-service/src/main/java/com/xx/gateway/filter/GatewayDetailLogFilter.java`
- **功能**: 读取并记录请求体和响应体
- **实现**: 实现 `GlobalFilter` 接口，包装请求/响应流
- **优先级**: -1（低于 GatewayLogFilter）
- **注意**: 因为需要读取 Body，会有性能影响，建议仅在开发/测试环境启用

```java
@Component
public class GatewayDetailLogFilter implements GlobalFilter, Ordered {
    // 1. 读取请求 Body
    // 2. 记录请求体内容
    // 3. 重新包装请求
    // 4. 记录响应体大小
}
```

#### 3. GatewayLogProperties（配置属性）

- **文件**: `gateway-service/src/main/java/com/xx/gateway/config/GatewayLogProperties.java`
- **功能**: 管理日志过滤器的配置
- **配置前缀**: `gateway.log`

```yaml
gateway:
  log:
    enabled: true
    detail-enabled: false
    max-body-length: 500
    log-headers: true
    log-query-params: true
```

## 最佳实践

### 1. 生产环境配置

不建议启用详细日志，因为：
- 需要读取和缓存 Body，性能开销大
- 可能记录敏感信息（密码、密钥等）
- 会增加网关延迟

推荐配置：

```yaml
gateway:
  log:
    enabled: true           # 启用基础日志
    detail-enabled: false   # 禁用详细日志
    log-headers: false      # 可选，禁用请求头记录以减少日志量
```

### 2. 开发/测试环境配置

可以启用详细日志用于调试：

```yaml
gateway:
  log:
    enabled: true
    detail-enabled: true
    max-body-length: 2000   # 可以增加，便于查看完整请求体
```

### 3. 日志输出控制

使用日志级别控制输出：

```yaml
logging:
  level:
    # 减少其他组件的日志噪声
    org.springframework.cloud.gateway: WARN
    org.springframework.web.reactive: WARN
    # 网关日志过滤器
    com.xx.gateway.filter: INFO
```

### 4. 追踪请求

详细日志会生成唯一的请求 ID，便于追踪单个请求从网关到各个微服务的完整链路。

请求 ID 格式：`{时间戳}-{随机数}`

示例：`1680000645123-8765`

## 性能考虑

### 基础日志性能影响
- **极小**：只是记录日志，不读取 Body
- **推荐在生产环境启用**

### 详细日志性能影响
- **中等**：需要读取、缓存、重新包装 Body
- **对大文件（几 MB）可能有明显影响**
- **仅建议在开发/测试环境启用**

### 优化建议

1. **按条件启用**：可根据请求特征条件启用详细日志
2. **限制 Body 大小**：通过 `max-body-length` 限制记录的 Body 长度
3. **异步处理**：日志输出已经是异步的
4. **分离日志文件**：将网关日志输出到独立的文件

## 常见问题

### Q: 为什么看不到路由之后的地址？
A: 路由之后的地址在 `exchange` 的 `gateway_route_uri` 属性中。如果为"未知"，表示没有匹配到路由规则。

### Q: 为什么详细日志中没有响应体内容？
A: 详细日志中记录的是响应体大小（`Content-Length`），而不是实际响应内容。这是因为响应体是流式的，不适合完整读取。

### Q: 性能问题如何解决？
A: 
1. 禁用详细日志
2. 减少日志级别
3. 使用采样日志（定期记录）
4. 使用分布式追踪系统（如 Jaeger）替代

### Q: 如何过滤某些请求不记录日志？
A: 可以在过滤器中添加条件逻辑，例如：

```java
@Override
public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
    String path = exchange.getRequest().getURI().getPath();
    // 过滤健康检查请求
    if (path.contains("/health") || path.contains("/metrics")) {
        return chain.filter(exchange);  // 跳过日志记录
    }
    // 记录日志...
}
```

## 下一步

可以考虑的增强功能：

1. **请求追踪 ID（MDC）**：集成 SLF4J 的 MDC，便于分布式日志追踪
2. **采样日志**：只记录特定比例的请求，降低性能开销
3. **敏感数据脱敏**：自动脱敏密码、密钥等敏感信息
4. **ELK 集成**：将日志导入 Elasticsearch 便于分析
5. **Jaeger 集成**：添加分布式追踪支持

