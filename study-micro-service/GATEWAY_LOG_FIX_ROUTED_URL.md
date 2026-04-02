# 网关日志 - 路由地址获取修复说明

## 问题描述

原始代码中获取"路由之后的地址"时使用了错误的属性名称，导致始终返回"未知"。

```java
// ❌ 错误的方式
URI routeUri = exchange.getAttribute("gateway_route_uri");
```

## 根本原因

Spring Cloud Gateway 中保存路由后目标地址的属性名称是：
- `org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR`

而不是 `gateway_route_uri`。

## 解决方案

已更新 `GatewayLogFilter.java`，实现了 `getRoutedUrl()` 方法，支持多种方式尝试获取路由地址：

### 方式 1：使用 ServerWebExchangeUtils 常量（推荐）
```java
URI routeUri = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);
if (routeUri != null) {
    return routeUri.toString();
}
```

### 方式 2：使用完整的属性路径
```java
Object uriAttr = exchange.getAttribute(
    "org.springframework.cloud.gateway.support.ServerWebExchangeUtils.routeUri"
);
if (uriAttr instanceof URI) {
    return ((URI) uriAttr).toString();
}
```

### 方式 3：遍历所有属性查找相关 URI
```java
for (String key : exchange.getAttributes().keySet()) {
    if (key.toLowerCase().contains("url") || key.toLowerCase().contains("uri")) {
        Object value = exchange.getAttribute(key);
        if (value instanceof URI) {
            return ((URI) value).toString();
        }
    }
}
```

## 修复后的效果

现在启动网关并发送请求后，日志中应该能看到正确的路由地址：

```
========== [网关请求开始] ==========
请求时间: 2026-04-02 17:09:45.123
原始请求地址: GET http://localhost:9000/api/user/1
请求查询参数: {}
请求头: Content-Type=application/json; User-Agent=curl/7.64.1
路由之后的地址: http://localhost:8081/api/user/1        ← ✅ 现在能正确显示！
响应状态码: 200
响应头: Content-Type=application/json; Content-Length=256
处理耗时: 45 ms
========== [网关请求结束] ==========
```

## 测试方法

1. **启动网关**
```bash
cd gateway-service
mvn spring-boot:run -Dspring-boot.run.arguments='--spring.profiles.active=dev'
```

2. **发送测试请求**
```bash
# 请求用户服务
curl http://localhost:9000/api/user/1

# 请求订单服务
curl -X POST http://localhost:9000/api/order \
  -H "Content-Type: application/json" \
  -d '{"userId": 1, "productName": "iPhone", "amount": 5999}'
```

3. **查看网关日志输出**
   - 应该看到"路由之后的地址"显示真实的后端服务地址
   - 如果是用户服务，应该显示 `http://localhost:8081/api/user/...`
   - 如果是订单服务，应该显示 `http://localhost:8082/api/order/...`

## 关键改进

| 方面 | 改进 |
|------|------|
| 属性获取 | 使用正确的 Spring Cloud Gateway 属性 |
| 容错能力 | 支持多种方式尝试获取地址 |
| 日志调试 | 添加 debug 日志帮助诊断 |
| 代码质量 | 使用 `isEmpty()` 替代 `length() == 0` |

## 后续说明

如果修复后仍然无法获取到路由地址，请：

1. **启用 DEBUG 日志**
```yaml
logging:
  level:
    com.xx.gateway.filter: DEBUG
```

2. **查看 DEBUG 日志输出**
   - 会显示找到的所有相关属性
   - 帮助理解网关的属性结构

3. **运行测试脚本**
```bash
chmod +x gateway-service/test-gateway-log.sh
./gateway-service/test-gateway-log.sh
```

## 文件更新

- **修改文件**: `gateway-service/src/main/java/com/xx/gateway/filter/GatewayLogFilter.java`
- **修改内容**:
  - 添加导入 `ServerWebExchangeUtils`
  - 添加 `getRoutedUrl()` 方法
  - 更新获取路由地址的逻辑

## 验证成功

修复成功的标志：
✅ 日志中显示"路由之后的地址"为具体的服务地址，而不是"未知"
✅ 地址与 `application.yml` 中配置的路由 URI 一致
✅ 无编译错误（仅有代码风格建议）

