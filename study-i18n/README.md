# 国际化示例：已完成第一、二阶段和第三阶段第一步

第一阶段提供语言上下文与静态文案；第二阶段增加响应字段翻译；第三阶段第一步提供独立的内存翻译中心。当前停在 3.1，持久化、缓存、Feign、网关逐阶段确认后再实现。

沿用 study_group 的 Java 21、Spring Boot 3.5.9；包名前缀为 `com.xx.i18n`，配置前缀为 `study`。

## 当前模块

| 模块 | 职责 |
|---|---|
| `i18n-common` | 统一响应、带资源键和占位参数的业务异常 |
| `i18n-starter` | 语言解析、上下文、静态资源、参数校验、异常处理和 HTTP 日志 |
| `i18n-response-starter` | 响应注解、字段收集、去重、翻译引擎接口及回填 |
| `business-server` | 静态国际化接口、商品响应示例、本地演示词典 |
| `translation-server` | 人工译文录入/更新、批量查询，进程内存存储 |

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

按顺序阅读 [第一阶段说明](docs/01-language.md)、[第二阶段说明](docs/02-response.md)、[第三阶段第一步](docs/03-translation-center.md)。

## 独立运行翻译中心（3.1）

```bash
bash scripts/run-translation.sh
```

中心默认监听 `127.0.0.1:18083`，可通过 `TRANSLATION_PORT` 改端口。它使用已有的统一响应、国际化校验和 HTTP 日志，没有依赖响应翻译 starter。

```bash
# 录入；同一语言、场景和原文再次录入时更新
curl -X PUT http://127.0.0.1:18083/translations \
  -H 'Content-Type: application/json' \
  -d '{"text":"健康茶","source":"zh_CN","target":"en_US","scene":"business.product","translation":"Wellness Tea"}'

# 批量查询，只返回命中的译文，以原文 SHA-256 为键
curl http://127.0.0.1:18083/translations/query \
  -H 'Content-Type: application/json' \
  -d '{"texts":["健康茶","未录入"],"source":"zh_CN","target":"en_US","scene":"business.product"}'
```

正文 source/target 严格使用 `zh_CN`、`en_US`、`zh_TW`。请求头语言只控制校验错误文案，不决定查询目标语言。启动时没有预置译文，重启后内存内容丢失。

业务服务当前仍使用 DemoTranslationEngine，尚未远程连接中心。修改中心译文不会改变 `/demo/products` 的结果；两者在 Feign 阶段接通。

## 验证

```bash
python3 scripts/verify.py
python3 scripts/verify_translation.py
```

脚本在独立端口启动业务进程，验证静态文案、语言优先级、异常、参数校验及响应字段翻译，共 32 项；完成后停止自己的进程。结果写入 `.run/last-verification.json`，日志位于 `.run/verification-business-server.log`。

中心自检独立启动和重启 translation-server，验证人工录入/更新、语言和场景隔离、输入校验及重启清空；报告位于 `.run/last-translation-verification.json`。本阶段实际结果见 [3.1 验证记录](docs/verification-center.md)。

裸字符串增量验收见 [裸 String 验证记录](docs/verification-raw-text.md)。CommonResult 直接文本模式的增量验收见 [DATA_TEXT 验证记录](docs/verification-data-text.md)。第二阶段基础实现结果见 [第二阶段验证记录](docs/verification-stage2.md)；[第一阶段记录](docs/verification.md) 作为历史保留。临时组件测试执行后删除，保留可重复运行的集成自检脚本。

## 后续阶段（尚未实现）

1. 第三阶段后续：译文持久化和缓存，完善人工译文管理。
2. 第四阶段：Feign API、远程翻译引擎与语言透传。
3. 第五阶段：网关、整体联调及真实供应商接入。

当前只交付 3.1 最小闭环，讲解并确认后再继续后续步骤。
