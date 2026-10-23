# 国际化示例：已完成第一、二阶段

第一阶段提供语言上下文与静态文案；第二阶段增加响应字段翻译。当前停在第二阶段，翻译中心、Feign、网关逐阶段确认后再实现。

沿用 study_group 的 Java 21、Spring Boot 3.5.9；包名前缀为 `com.xx.i18n`，配置前缀为 `study`。

## 当前模块

| 模块 | 职责 |
|---|---|
| `i18n-common` | 统一响应、带资源键和占位参数的业务异常 |
| `i18n-starter` | 语言解析、上下文、静态资源、参数校验、异常处理和 HTTP 日志 |
| `i18n-response-starter` | 响应注解、字段收集、去重、翻译引擎接口及回填 |
| `business-server` | 静态国际化接口、商品响应示例、本地演示词典 |

语言优先级：`X-Language` → `Accept-Language` → 简体中文。只支持 `en_US`、`zh_CN`、`zh_TW`，兼容连字符写法；多值头沿用原项目取第一项的规则。

静态链路：请求语言 → `MessageSource` / Bean Validation → 国际化消息。

响应链路：Controller 返回对象 → `ResponseBodyAdvice` → 收集 `@I18nField` → 去重调用 `TranslationEngine` → 将译文填入 JSON 副本。

## 运行

确保 `java -version` 和 `mvn -version` 都使用 **JDK 21**。父项目的 Lombok 版本不适合用默认 JDK 25 编译。

```bash
cd /Users/hyy/personal/code/study_group/study-i18n
mvn clean package
bash scripts/run.sh
```

只启动一个业务服务，默认监听 `127.0.0.1:18082`，日志输出到终端，Ctrl+C 停止。无需数据库和外部服务。

```bash
# 第一阶段：静态文案
curl -H 'X-Language: en_US' http://127.0.0.1:18082/demo/locale

# 第二阶段：商品名、描述、标签变为英文
curl -H 'X-Language: en_US' http://127.0.0.1:18082/demo/products

# 繁体中文；zh_CN 则直接返回原文
curl -H 'X-Language: zh_TW' http://127.0.0.1:18082/demo/products

# 直接翻译 CommonResult<String> 的 data
curl -H 'X-Language: en_US' http://127.0.0.1:18082/demo/products/text

# 裸 String 响应也使用 DATA_TEXT，响应保持纯文本
curl -H 'X-Language: en_US' http://127.0.0.1:18082/demo/products/text/raw

# 未启用接口注解，仍返回中文
curl -H 'X-Language: en_US' http://127.0.0.1:18082/demo/products/plain

# 演示词典没有收录商品名，名称保留原文，其余字段正常翻译
curl -H 'X-Language: en_US' http://127.0.0.1:18082/demo/products/unknown
```

英文响应中 `name` 是 `Wellness Tea`，但未标注的 `code` 仍为 `健康茶`。ID、价格和图片 URL 保持原值。当前只有固定演示词典，无法翻译任意文本。

`@I18nResponse` 默认使用 `ANNOTATED_FIELDS` 模式；返回 `CommonResult<String>` 或裸 `String` 时，显式设置 `mode = I18nResponse.Mode.DATA_TEXT`，翻译字符串 `data` 或整个返回文本。外层 `msg` 等字段不参与翻译，非字符串 `data` 保持原样。

按顺序阅读 [第一阶段说明](docs/01-language.md)、[第二阶段说明](docs/02-response.md)。

## 验证

```bash
python3 scripts/verify.py
```

脚本在独立端口启动业务进程，验证静态文案、语言优先级、异常、参数校验及响应字段翻译，共 32 项；完成后停止自己的进程。结果写入 `.run/last-verification.json`，日志位于 `.run/verification-business-server.log`。

裸字符串增量验收见 [裸 String 验证记录](docs/verification-raw-text.md)。CommonResult 直接文本模式的增量验收见 [DATA_TEXT 验证记录](docs/verification-data-text.md)。第二阶段基础实现结果见 [第二阶段验证记录](docs/verification-stage2.md)；[第一阶段记录](docs/verification.md) 作为历史保留。临时组件测试执行后删除，保留可重复运行的集成自检脚本。

## 后续阶段（尚未实现）

1. 第三阶段：统一翻译中心、译文缓存和人工译文管理。
2. 第四阶段：Feign API、远程翻译引擎与语言透传。
3. 第五阶段：网关、整体联调及真实供应商接入。

第二阶段确认后再进入第三阶段。
