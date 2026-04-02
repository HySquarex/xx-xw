# 网关日志功能 - 快速开始

## 5 分钟快速启用

### 第 1 步：已集成的文件

以下文件已经创建并集成到项目中：

```
gateway-service/
├── src/main/java/com/xx/gateway/
│   ├── filter/
│   │   ├── GatewayLogFilter.java           ✅ 基础日志过滤器
│   │   └── GatewayDetailLogFilter.java     ✅ 详细日志过滤器
│   └── config/
│       └── GatewayLogProperties.java       ✅ 配置属性
└── src/main/resources/
    └── application.yml                     ✅ 配置文件（已更新）
```

### 第 2 步：启动网关

```bash
cd study-micro-service/gateway-service
mvn spring-boot:run
```

或在 IDE 中直接运行 `GatewayServiceApplication`

### 第 3 步：查看日志

访问任何通过网关的请求，例如：

```bash
curl http://localhost:9000/api/user/1
```

网关会自动输出日志：

```
========== [网关请求开始] ==========
请求时间: 2026-04-02 10:30:45.123
原始请求地址: GET http://localhost:9000/api/user/1
请求查询参数: {}
请求头: Content-Type=application/json; User-Agent=...
路由之后的地址: http://localhost:8081/api/user/1
响应状态码: 200
响应头: Content-Type=application/json; Content-Length=256
处理耗时: 45 ms
========== [网关请求结束] ==========
```

## 常用配置

### 只启用基础日志（推荐生产环境）

```yaml
gateway:
  log:
    enabled: true
    detail-enabled: false
    log-headers: true
    log-query-params: true
```

### 启用详细日志（用于调试）

```yaml
gateway:
  log:
    enabled: true
    detail-enabled: true
    max-body-length: 1000
    log-headers: true
    log-query-params: true
```

### 禁用所有日志

```yaml
gateway:
  log:
    enabled: false
```

## 测试场景

### 测试 1：查看基础请求日志

```bash
# 发送 GET 请求
curl -v http://localhost:9000/api/user/1

# 网关输出：
# - 原始请求地址
# - 路由后地址
# - 响应状态码
# - 处理耗时
```

### 测试 2：查看 POST 请求和请求头

```bash
curl -X POST http://localhost:9000/api/order \
  -H "Content-Type: application/json" \
  -d '{"userId": 1, "amount": 100}'

# 网关输出：
# - 请求方法、地址、查询参数
# - 请求头（Content-Type 等）
# - 响应状态和响应头
```

### 测试 3：启用详细日志查看请求体

修改配置：

```yaml
gateway:
  log:
    detail-enabled: true
```

然后重启网关并发送请求：

```bash
curl -X POST http://localhost:9000/api/order \
  -H "Content-Type: application/json" \
  -d '{"userId": 1, "productName": "iPhone", "amount": 5999}'

# 网关输出详细日志，包括：
# - 完整的请求体内容
# - 响应体大小
# - 唯一的请求 ID
```

## 日志级别控制

### 只显示网关日志

```yaml
logging:
  level:
    root: WARN                              # 其他组件只显示警告
    org.springframework.cloud.gateway: WARN # Gateway 框架日志
    com.xx.gateway.filter: INFO             # 网关过滤器日志
```

### 显示详细的 Spring 日志

```yaml
logging:
  level:
    root: DEBUG
    com.xx.gateway.filter: INFO
```

## 常见操作

### 在特定时段启用详细日志

修改 `GatewayDetailLogFilter.java`，添加时间判断：

```java
@Override
public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
    // 仅在调试时间段启用
    LocalDateTime now = LocalDateTime.now();
    if (now.getHour() >= 9 && now.getHour() <= 17) {
        if (!logProperties.isDetailEnabled()) {
            return chain.filter(exchange);
        }
    }
    // ... 记录日志
}
```

### 为某些路径启用日志

修改过滤器，添加路径过滤：

```java
@Override
public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
    String path = exchange.getRequest().getURI().getPath();
    
    // 跳过健康检查
    if (path.startsWith("/health") || path.startsWith("/metrics")) {
        return chain.filter(exchange);
    }
    
    // 只记录 API 请求
    if (!path.startsWith("/api/")) {
        return chain.filter(exchange);
    }
    
    // 记录日志...
}
```

## 故障排除

### 问题 1：看不到网关日志

**检查项：**
1. 确认 `gateway.log.enabled: true`
2. 确认日志级别 `com.xx.gateway.filter: INFO`
3. 查看是否有过滤器跳过了日志记录
4. 检查请求是否真的通过了网关

### 问题 2：详细日志显示不完整

**原因：** 大请求体会被截断

**解决：** 增加 `max-body-length` 配置

```yaml
gateway:
  log:
    max-body-length: 5000  # 增大到 5000 字符
```

### 问题 3：网关性能下降

**原因：** 详细日志读取 Body 有性能开销

**解决：** 禁用详细日志或仅在需要时启用

```yaml
gateway:
  log:
    detail-enabled: false
```

## 下一步

详细配置请查看：`GATEWAY_LOG_GUIDE.md`

常见问题和高级用法：
- 如何采样日志（只记录 10% 的请求）
- 如何集成 ELK 日志系统
- 如何添加分布式追踪
- 如何脱敏敏感信息

