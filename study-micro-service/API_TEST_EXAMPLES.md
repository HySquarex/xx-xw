# API 接口测试示例

本文档提供详细的 API 接口测试示例，包括 cURL 命令和 HTTP 请求格式。

## 环境准备

确保以下服务已启动:
- Nacos Server (http://localhost:8848/nacos)
- User Service (localhost:8081)
- Order Service (localhost:8082)
- Gateway Service (localhost:9000)

## 一、用户服务接口

### 1.1 用户注册

**请求**:
```bash
curl -X POST http://localhost:9000/api/user/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "zhangsan",
    "password": "123456",
    "nickname": "张三",
    "email": "zhangsan@example.com",
    "phone": "13800138000"
  }'
```

**成功响应** (200):
```json
{
  "code": 200,
  "message": "注册成功",
  "data": {
    "id": 1,
    "username": "zhangsan",
    "nickname": "张三",
    "email": "zhangsan@example.com",
    "phone": "13800138000",
    "avatar": null,
    "status": 1,
    "createTime": "2024-01-01T10:00:00"
  }
}
```

**失败响应** (用户名已存在):
```json
{
  "code": 500,
  "message": "用户名已存在",
  "data": null
}
```

**失败响应** (参数校验失败):
```json
{
  "code": 500,
  "message": "用户名必须是 3-20 位的字母、数字或下划线",
  "data": null
}
```

---

### 1.2 查询用户信息

**请求**:
```bash
curl -X GET http://localhost:9000/api/user/1
```

**成功响应**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "id": 1,
    "username": "zhangsan",
    "nickname": "张三",
    "email": "zhangsan@example.com",
    "phone": "13800138000",
    "avatar": null,
    "status": 1,
    "createTime": "2024-01-01T10:00:00"
  }
}
```

**失败响应** (用户不存在):
```json
{
  "code": 500,
  "message": "用户不存在",
  "data": null
}
```

---

### 1.3 健康检查

**请求**:
```bash
curl -X GET http://localhost:9000/api/user/health
```

**响应**:
```json
{
  "code": 200,
  "message": "user-service is running",
  "data": null
}
```

---

## 二、订单服务接口

### 2.1 创建订单

**请求**:
```bash
curl -X POST http://localhost:9000/api/order/create \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1,
    "productName": "iPhone 15 Pro Max",
    "amount": 9999.00,
    "remark": "测试订单，使用分布式事务"
  }'
```

**成功响应**:
```json
{
  "code": 200,
  "message": "订单创建成功",
  "data": {
    "id": 1,
    "orderNo": "1704067200000123456",
    "userId": 1,
    "username": "zhangsan",
    "productName": "iPhone 15 Pro Max",
    "amount": 9999.00,
    "status": 0,
    "remark": "测试订单，使用分布式事务",
    "createTime": "2024-01-01T10:00:00"
  }
}
```

**字段说明**:
- `orderNo`: 使用雪花算法生成的唯一订单号
- `status`: 0-待支付，1-已支付，2-已发货，3-已完成，4-已取消
- `username`: 通过 Feign 调用用户服务获取

**失败响应** (用户不存在):
```json
{
  "code": 500,
  "message": "用户不存在",
  "data": null
}
```

**失败响应** (参数校验失败):
```json
{
  "code": 500,
  "message": "订单金额必须大于 0",
  "data": null
}
```

---

### 2.2 查询订单信息

**请求**:
```bash
curl -X GET http://localhost:9000/api/order/1
```

**成功响应**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "id": 1,
    "orderNo": "1704067200000123456",
    "userId": 1,
    "username": "zhangsan",
    "productName": "iPhone 15 Pro Max",
    "amount": 9999.00,
    "status": 0,
    "remark": "测试订单，使用分布式事务",
    "createTime": "2024-01-01T10:00:00"
  }
}
```

**失败响应** (订单不存在):
```json
{
  "code": 500,
  "message": "订单不存在",
  "data": null
}
```

---

### 2.3 健康检查

**请求**:
```bash
curl -X GET http://localhost:9000/api/order/health
```

**响应**:
```json
{
  "code": 200,
  "message": "order-service is running",
  "data": null
}
```

---

## 三、网关端点

### 3.1 Actuator 健康检查

**请求**:
```bash
curl -X GET http://localhost:9000/actuator/health
```

**响应**:
```json
{
  "status": "UP",
  "components": {
    "discoveryComposite": {
      "description": "Spring Cloud Discovery Client",
      "status": "UP",
      "components": {
        "nacos": {
          "description": "Nacos Discovery Client",
          "status": "UP"
        }
      }
    },
    "ping": {
      "description": "Ping checks",
      "status": "UP"
    }
  }
}
```

---

### 3.2 Actuator 应用信息

**请求**:
```bash
curl -X GET http://localhost:9000/actuator/info
```

**响应**:
```json
{
  "git": {
    "branch": "HEAD",
    "commit": {
      "id": "abc1234",
      "time": "2024-01-01T10:00:00Z"
    }
  },
  "build": {
    "artifact": "gateway-service",
    "group": "com.xx",
    "name": "gateway-service",
    "version": "1.0-SNAPSHOT"
  }
}
```

---

## 四、完整业务流程测试

### 场景：注册用户 → 创建订单 → 查询订单

#### 步骤 1: 注册新用户

```bash
# 注册用户
curl -X POST http://localhost:9000/api/user/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "lisi",
    "password": "123456",
    "nickname": "李四",
    "email": "lisi@example.com",
    "phone": "13900139000"
  }'
```

记录返回的用户 ID（假设为 2）

---

#### 步骤 2: 为该用户创建订单

```bash
# 创建订单
curl -X POST http://localhost:9000/api/order/create \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 2,
    "productName": "MacBook Pro 16 寸",
    "amount": 19999.00,
    "remark": "购买笔记本电脑"
  }'
```

记录返回的订单 ID（假设为 2）

---

#### 步骤 3: 查询订单详情

```bash
# 查询订单
curl -X GET http://localhost:9000/api/order/2
```

验证返回的订单信息是否正确

---

#### 步骤 4: 查询用户信息（验证 Feign 调用）

```bash
# 查询用户
curl -X GET http://localhost:9000/api/user/2
```

验证订单中的 username 是否与查询结果一致

---

## 五、错误场景测试

### 5.1 测试参数校验

**测试 1**: 用户名为空
```bash
curl -X POST http://localhost:9000/api/user/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "",
    "password": "123456"
  }'
```
预期响应：`用户名不能为空`

**测试 2**: 密码长度不足
```bash
curl -X POST http://localhost:9000/api/user/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "validuser",
    "password": "12"
  }'
```
预期响应：`密码长度必须是 6-20 位`

**测试 3**: 邮箱格式错误
```bash
curl -X POST http://localhost:9000/api/user/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "123456",
    "email": "invalid-email"
  }'
```
预期响应：`邮箱格式不正确`

---

### 5.2 测试分布式事务回滚

修改 `OrderServiceImpl.java`，在创建订单后故意抛出异常:

```java
@Override
@GlobalTransactional
public OrderResponse createOrder(CreateOrderRequest request) {
    // ... 前面的代码
    
    this.save(order);
    
    // 模拟异常，测试事务回滚
    throw new RuntimeException("测试分布式事务回滚");
}
```

重新编译并启动服务，然后调用创建订单接口:

```bash
curl -X POST http://localhost:9000/api/order/create \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1,
    "productName": "Test Product",
    "amount": 100.00
  }'
```

**预期结果**:
- 订单表不会插入数据（事务回滚）
- 返回错误信息

---

### 5.3 测试服务降级（熔断）

停止用户服务，然后调用订单服务的创建订单接口:

```bash
# 停止 user-service
# 然后调用
curl -X POST http://localhost:9000/api/order/create \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 999,
    "productName": "Test",
    "amount": 100.00
  }'
```

**预期响应** (降级处理):
```json
{
  "code": 503,
  "message": "用户服务暂时不可用，请稍后重试",
  "data": {
    "id": 999,
    "username": "未知用户",
    "nickname": "未知用户"
  }
}
```

---

## 六、性能测试

### 6.1 使用 Apache Bench (ab) 进行压力测试

**安装 ab**:
```bash
# macOS
brew install apache-bench

# Ubuntu/Debian
sudo apt-get install apache2-utils
```

**测试用户注册接口** (1000 个请求，100 个并发):
```bash
ab -n 1000 -c 100 \
   -p register.json \
   -T application/json \
   http://localhost:9000/api/user/register
```

其中 `register.json` 内容:
```json
{
  "username": "testuser%d",
  "password": "123456",
  "nickname": "测试用户",
  "email": "test%d@example.com",
  "phone": "13800138000"
}
```

**查看测试结果**:
```
Server Software:        Spring Cloud Gateway
Server Port:            9000

Document Path:          /api/user/register
Document Length:        150 bytes

Concurrency Level:      100
Time taken for tests:   5.234 seconds
Complete requests:      1000
Failed requests:        0
Requests per second:    191.08 [#/sec] (mean)
Time per request:       523.400 [ms] (mean)
Time per request:       5.234 [ms] (mean, across all concurrent requests)
Transfer rate:          28.45 [Kbytes/sec] received

Connection Times (ms)
              min  mean[+/-sd] median   max
Connect:        1    5   2.1      5      15
Processing:    50  450 120.5    430    1200
Waiting:       45  420 115.2    400    1100
Total:         55  455 121.3    435    1215

Percentage of the requests served within a certain time (ms)
  50%    435
  66%    500
  75%    550
  80%    600
  90%    700
  95%    850
  98%   1000
  99%   1100
 100%   1215 (longest request)
```

---

### 6.2 使用 JMeter 进行图形化测试

1. 下载并安装 JMeter
2. 创建测试计划
3. 添加线程组（设置线程数和循环次数）
4. 添加 HTTP Request 采样器
5. 添加监听器查看结果
6. 运行测试并分析结果

---

## 七、Postman 集合

可以导入以下 Postman Collection 进行测试:

```json
{
  "info": {
    "name": "微服务系统 API 测试",
    "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"
  },
  "item": [
    {
      "name": "用户服务",
      "item": [
        {
          "name": "用户注册",
          "request": {
            "method": "POST",
            "header": [{"key": "Content-Type", "value": "application/json"}],
            "body": {
              "mode": "raw",
              "raw": "{\n  \"username\": \"zhangsan\",\n  \"password\": \"123456\",\n  \"nickname\": \"张三\",\n  \"email\": \"zhangsan@example.com\",\n  \"phone\": \"13800138000\"\n}"
            },
            "url": {
              "raw": "http://localhost:9000/api/user/register",
              "protocol": "http",
              "host": ["localhost"],
              "port": "9000",
              "path": ["api", "user", "register"]
            }
          }
        },
        {
          "name": "查询用户",
          "request": {
            "method": "GET",
            "url": {
              "raw": "http://localhost:9000/api/user/1",
              "protocol": "http",
              "host": ["localhost"],
              "port": "9000",
              "path": ["api", "user", "1"]
            }
          }
        }
      ]
    },
    {
      "name": "订单服务",
      "item": [
        {
          "name": "创建订单",
          "request": {
            "method": "POST",
            "header": [{"key": "Content-Type", "value": "application/json"}],
            "body": {
              "mode": "raw",
              "raw": "{\n  \"userId\": 1,\n  \"productName\": \"iPhone 15 Pro\",\n  \"amount\": 7999.00,\n  \"remark\": \"测试订单\"\n}"
            },
            "url": {
              "raw": "http://localhost:9000/api/order/create",
              "protocol": "http",
              "host": ["localhost"],
              "port": "9000",
              "path": ["api", "order", "create"]
            }
          }
        },
        {
          "name": "查询订单",
          "request": {
            "method": "GET",
            "url": {
              "raw": "http://localhost:9000/api/order/1",
              "protocol": "http",
              "host": ["localhost"],
              "port": "9000",
              "path": ["api", "order", "1"]
            }
          }
        }
      ]
    }
  ]
}
```

---

## 八、常见问题排查

### Q1: 请求返回 503 Service Unavailable

**原因**: 服务未注册到 Nacos 或网关无法路由

**解决**:
1. 检查服务是否启动
2. 访问 Nacos 控制台查看服务列表
3. 检查 Gateway 日志

---

### Q2: 请求超时

**原因**: 数据库连接慢或网络问题

**解决**:
1. 检查数据库是否可访问
2. 增加超时时间配置
3. 查看服务日志

---

### Q3: 分布式事务不生效

**原因**: Seata 配置错误或 undo_log 表不存在

**解决**:
1. 检查 Seata Server 是否启动
2. 确认数据库中有 undo_log 表
3. 检查 seata 配置中的事务组

---

### Q4: Feign 调用失败

**原因**: 服务名错误或接口路径不匹配

**解决**:
1. 检查 @FeignClient 注解中的服务名
2. 确认接口路径和参数
3. 查看服务提供者日志

---

**提示**: 更多高级测试功能请参考 Sentinel Dashboard 和 SkyWalking 文档。
