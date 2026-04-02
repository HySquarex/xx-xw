# Feign + Sentinel 降级机制调试指南

## 问题症状
下游服务返回业务错误（code != 200），但 FallbackFactory 没有被触发。

## 解决方案

### 1. 自定义 Decoder 检测业务错误
**文件**: `micro-common/src/main/java/com/xx/micro/common/feign/CustomBusinessDecoder.java`

当下游返回 HTTP 200 但业务错误时，需要在 Decoder 层检测并抛出异常：
```java
if (code != 200) {
    log.error("检测到业务错误响应，code={}, msg={}", code, msg);
    throw new DecodeException(response.status(), "Business Error: ...", response.request());
}
```

**关键点**：
- 抛出的必须是 `DecodeException` 或其他标准异常
- `DecodeException` 会被 Feign 传给 ErrorDecoder 处理
- 异常最终会触发 FallbackFactory

### 2. Feign 客户端配置 FallbackFactory
**文件**: `order-service/src/main/java/com/xx/order/client/UserClient.java`

```java
@FeignClient(name = "user-service", 
             fallbackFactory = UserClientFallbackFactory.class,  // 关键！
             configuration = FeignConfig.class)
public interface UserClient {
    // ...
}
```

### 3. 实现 FallbackFactory
**文件**: `order-service/src/main/java/com/xx/order/client/UserClientFallbackFactory.java`

当 Feign 调用失败时，会调用此工厂创建降级实例：
```java
@Component
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {
    
    @Override
    public UserClient create(Throwable cause) {
        log.error("用户服务调用降级，原因：{}", cause.getMessage());
        
        return new UserClient() {
            @Override
            public Result<UserResponse> getUserById(Long id) {
                // 返回降级数据或抛出异常
                Result<UserResponse> result = new Result<>();
                result.setCode(503);
                result.setMessage("用户服务暂时不可用");
                return result;
            }
            // ...
        };
    }
}
```

### 4. 业务方法处理降级响应
**文件**: `order-service/src/main/java/com/xx/order/service/impl/OrderServiceImpl.java`

```java
public OrderResponse createOrder(CreateOrderRequest request) {
    // Feign 调用，如果异常会触发降级
    Result<UserResponse> userResult = userClient.getUserById(request.getUserId());
    
    // 检查降级或错误响应
    if (userResult == null || userResult.getCode() != 200) {
        String errorMsg = userResult != null ? userResult.getMessage() : "服务无响应";
        log.error("调用用户服务失败：{}", errorMsg);
        throw new BusinessException("调用用户服务失败：" + errorMsg);
    }
    
    // 业务继续...
}
```

**关键点**：
- 不要在业务方法上加 `@SentinelResource`，这样会熔断整个业务方法
- 降级发生在 Feign 接口层，业务方法正常继续执行

### 5. 配置文件
**文件**: `order-service/src/main/resources/application.yml`

```yaml
feign:
  sentinel:
    enabled: true  # 启用 Sentinel 对 Feign 的保护

spring:
  # ... 其他配置
```

## 工作流程

```
正常流程：
  Feign 客户端 → 发送请求 → 获得 HTTP 200 响应
  ↓
  CustomBusinessDecoder 检查业务码 (code == 200) → 正常返回
  
业务错误流程：
  Feign 客户端 → 发送请求 → 获得 HTTP 200 响应但 code = 500
  ↓
  CustomBusinessDecoder 检查业务码 (code != 200) → 抛出 DecodeException
  ↓
  Feign 捕获异常 → 交给 ErrorDecoder 处理
  ↓
  SentinelInvocationHandler 捕获异常 → 调用 FallbackFactory.create(cause)
  ↓
  返回降级响应
  ↓
  业务方法收到降级结果，检查 code != 200，抛出 BusinessException
  ↓
  全局异常处理器捕获 → 返回错误响应给客户端
```

## 调试技巧

### 1. 查看日志确认 Decoder 工作
```
ERROR com.xx.micro.common.feign.CustomBusinessDecoder - 
  CustomBusinessDecoder: 检测到业务错误响应，code=500, msg=...
```

### 2. 查看日志确认 FallbackFactory 被触发
```
ERROR com.xx.order.client.UserClientFallbackFactory - 
  用户服务调用降级，原因：com.xx.micro.common.exception.BusinessException: ...
```

### 3. 如果没有看到降级日志
- 检查 Decoder 是否抛出了异常
- 检查 FallbackFactory 是否被正确注入（@Component）
- 检查 @FeignClient 上是否配置了 fallbackFactory
- 检查 Sentinel 控制台是否配置了熔断规则（如果配置了，会影响触发)

## 与 Sentinel 熔断的关系

- **Feign 的 FallbackFactory**：处理单次调用失败，立即返回降级响应
- **Sentinel 的熔断**：处理错误率/响应时间超过阈值，熔断后所有请求都快速失败

两者可以共存：
1. 先由 FallbackFactory 处理各种异常
2. Sentinel 监控调用情况，如果错误率过高则熔断
3. 熔断后，直接触发 FallbackFactory 返回降级响应

## 常见问题

**Q: 为什么异常被抛出但 FallbackFactory 没触发？**
A: 
- Decoder 没有抛出异常（检查日志）
- Decoder 抛出的异常类型不对（必须是 DecodeException）
- FallbackFactory 没有被正确配置或注入
- Sentinel 的其他配置干扰了流程

**Q: 为什么 FallbackFactory 被触发了，但业务方法还继续抛异常？**
A: 这是正常的。FallbackFactory 返回降级响应，业务方法检查响应码如果不是 200，应该抛出异常进行处理。

**Q: 是否可以在业务方法上加 @SentinelResource？**
A: 不建议。@SentinelResource 会在业务方法级别熔断，下游服务异常时整个业务方法都不执行。应该只在 Feign 接口层处理降级。


