# 国际化示例：第一阶段

当前只完成**语言上下文与静态文案**。响应字段翻译、翻译中心、Feign 调用和网关留待后续阶段，逐阶段确认后再实现。

沿用 study_group 的 Java 21、Spring Boot 3.5.9；包名前缀为 `com.xx.i18n`，配置前缀为 `study`。

## 当前模块

| 模块 | 职责 |
|---|---|
| `i18n-common` | 统一响应、带资源键和占位参数的业务异常 |
| `i18n-starter` | 语言解析、上下文、跨 JAR 静态资源、参数校验、异常处理和 HTTP 日志 |
| `business-server` | 可独立启动的静态国际化示例 |

调用链：请求语言头 → `LocaleContextFilter` / MVC `LocaleResolver` → 当前语言 → `MessageSource` / Bean Validation → 统一响应。

语言优先级：`X-Language` → `Accept-Language` → 简体中文。本阶段及后续阶段只支持 `en_US`（英语）、`zh_CN`（简体中文）、`zh_TW`（繁体中文）；多值头沿用原项目取第一项的规则。

## 运行第一阶段

确保 `java -version` 和 `mvn -version` 都使用 **JDK 21**。父项目的 Lombok 版本不适合用默认 JDK 25 编译。

```bash
cd /Users/hyy/personal/code/study_group/study-i18n
mvn clean package
bash scripts/run.sh
```

只启动一个业务服务，默认监听 `127.0.0.1:18082`，日志输出到终端，Ctrl+C 停止。无需数据库和外部服务。

```bash
# 默认中文欢迎文案
curl http://127.0.0.1:18082/demo/locale

# language=en-US，message=Welcome to the i18n demo
curl -H 'X-Language: en-US' http://127.0.0.1:18082/demo/locale

# HTTP 400，msg=Product 99 does not exist
curl -H 'X-Language: en-US' http://127.0.0.1:18082/demo/error

# HTTP 400，msg=Product name is required
curl -H 'X-Language: en-US' -H 'Content-Type: application/json' \
  -d '{"name":""}' http://127.0.0.1:18082/demo/validate
```

实现顺序和代码入口见 [第一阶段说明](docs/01-language.md)。

## 验证

```bash
python3 scripts/verify.py
```

脚本在独立端口启动一个业务进程，验证静态文案、语言优先级、异常和参数校验，然后停止自己的进程。结果写入 `.run/last-verification.json`，日志位于 `.run/verification-business-server.log`。

本次实际结果见 [验证记录](docs/verification.md)。不保留新增的临时单元测试文件。

## 后续阶段（尚未实现）

1. 第二阶段：响应注解、字段提取与回填、翻译引擎接口。
2. 第三阶段：统一翻译中心、译文缓存和人工译文管理。
3. 第四阶段：Feign API、远程翻译引擎与语言透传。
4. 第五阶段：网关、整体联调及真实供应商接入。

第一阶段确认后再进入第二阶段。
