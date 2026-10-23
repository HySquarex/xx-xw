# 第四阶段第二步：接通自动响应翻译

本步完成不含持久化的基本功能闭环。默认业务引擎已从 DemoTranslationEngine 切换为 RemoteTranslationEngine，演示词典生产实现已删除。原有 DTO、Controller 的响应格式和翻译注解继续使用。

## 本次改动

新增普通 JAR 模块 translation-client，依赖 translation-api、i18n-response-starter 和 OpenFeign starter。业务服务只需依赖 translation-client，中心仍不依赖客户端模块，避免中心反过来远程调用自身。

TranslationClientAutoConfiguration 通过 AutoConfiguration.imports 加载：

1. 注册 TranslationApi 的 Feign 代理。
2. 在响应翻译自动配置之前提供 TranslationEngine Bean。
3. 使用 ConditionalOnMissingBean，已有自定义引擎时不额外创建远程引擎。

业务启动类中的 EnableFeignClients 移至客户端自动配置，避免重复注册。业务服务中原有 URL 和超时配置继续有效。

## 阅读入口

先看 [RemoteTranslationEngine](../translation-client/src/main/java/com/xx/i18n/translation/client/RemoteTranslationEngine.java)，再看 [TranslationClientAutoConfiguration](../translation-client/src/main/java/com/xx/i18n/translation/client/TranslationClientAutoConfiguration.java)。

`translate` 只完成协议适配：

- 把 TranslationRequest 中的 Locale 转成 zh_CN / en_US / zh_TW，保留文本集合和 scene。
- 调用已有 TranslationApi.translate，记录第三方请求和响应 JSON。
- 返回中心给出的 SHA-256 → 译文映射，不按返回顺序匹配。
- Feign 连接、读取超时、HTTP 错误、解码失败，以及中心业务错误或空响应时，返回空映射。

ResponseTranslator 仍按 hash 为每个 TextSlot 查找译文。缺失或空白时不执行 writer，因此保留原值；部分成功时只回填成功项。更外层 Advice 原有异常保护继续保留，出现未预期错误时返回原业务对象。

## 两类接口的错误策略

| 接口 | 中心不可用时 |
|---|---|
| `/demo/translation/remote` | 显式请求翻译服务，返回 502 和本地国际化错误文案 |
| `/demo/products`、`/text`、`/text/raw` | 翻译是业务响应增强，原业务成功响应保持成功，文本保留中文 |

这种区别是刻意保留的。中心业务返回部分译文属于成功响应，RemoteTranslationEngine 不把它误判为网络异常。

## 运行

JDK 21 下在 study-i18n 目录运行 `mvn clean package`。使用 clean 是为了清理已删除 DemoTranslationEngine 的旧 class，防止两个引擎残留。

终端一加载 `.run/aliyun.env` 后运行 `bash scripts/run-translation.sh`；终端二运行 `bash scripts/run.sh`。业务服务不需要阿里云密钥。

```bash
curl -H 'X-Language: en_US' http://127.0.0.1:18082/demo/products
curl -H 'X-Language: en_US' http://127.0.0.1:18082/demo/products/text
curl -H 'X-Language: zh_TW' http://127.0.0.1:18082/demo/products/text/raw
```

要避免真实 API 调用，可以关闭供应商并先用中心 PUT /translations 维护译文，source=zh_CN、scene=business.product。中心没有译文且供应商关闭时，自动响应保留原文，不再从本地词典找答案。

中心默认地址为 http://127.0.0.1:18083，可用 TRANSLATION_SERVER_URL 修改；无需注册中心。业务端现有 Feign 连接超时 1 秒、读取超时 10 秒，默认不重试；中心调用阿里云仍有自己的有限重试。

## 验证和限制

`python3 scripts/verify.py` 现在会启动两个真实服务，并向中心录入原有测试文案，继续验证原 32 项行为，再验证中心更新、批量去重和离线降级。词典只作为集成测试数据，生产 Bean 已删除。

加载凭据后执行 `python3 scripts/verify.py --live` 可验证真实自动翻译，正常请求 4 次 API，失败可能重试。详情见 [4.2 验证记录](verification-remote.md)。

当前采用同步 Feign 调用，不移植参考项目的分批、独立线程池和整体 deadline。读取超时不保证取消中心已发出的 API 请求；大批量响应、并发冷缓存需后续增加预算与并发治理。中心译文仍在内存。

完整架构和时序见 [整体实现总结](architecture.md)，第一版、第二版和本示例的差异见 [版本对比](version-comparison.md)。
