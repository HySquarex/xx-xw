# 第一阶段：语言上下文与静态文案

第一阶段由 `i18n-common`、`i18n-starter`、`business-server` 三个模块组成。本文保留第一阶段的学习顺序。

本阶段及后续阶段只保留 `en_US`、`zh_CN`、`zh_TW`。请求头兼容下划线和连字符，响应头使用 `en-US`、`zh-CN`、`zh-TW`。不支持的自定义语言会继续尝试 `Accept-Language`；仍无法匹配时使用 `zh_CN`。

## 按调用链阅读

1. `i18n-common` 定义 `CommonResult` 和 `BusinessException`。业务异常携带资源键与占位参数，由响应边界解析成当前语言。
2. `i18n-starter` 的 `I18nLocaleUtils` 依次读取 `X-Language`、`Accept-Language`，将支持的语言规范化，无法识别时使用简体中文。
3. `LocaleContextFilter` 设置自有 TTL 上下文和 Spring 的 `LocaleContextHolder`，请求结束时在 `finally` 中清理。MVC 的 `LocaleResolver` 使用同一解析规则，防止 DispatcherServlet 重建上下文时覆盖自定义语言。
4. `MergedPropertiesMessageSource` 使用 `classpath*:` 合并多个 JAR 中的 `i18n/global`、`errors`、`literal`、`validation` UTF-8 资源。公共资源放在 starter，业务资源放在 business-server。
5. `I18nAutoConfiguration` 注册上述组件，并把消息源交给 `LocalValidatorFactoryBean`。Bean Validation 通过当前请求语言解析 `{validation.product.name}`。
6. `GlobalExceptionHandler` 统一处理业务异常和参数校验失败。错误键 `error.product.not-found` 中的 `{0}` 会替换成商品编号。
7. `RequestResponseLogFilter` 统一记录 HTTP 路径、查询串、请求和响应正文，Controller 不重复输出日志。

## 本阶段接口

| 接口 | 观察内容 |
|---|---|
| `GET /demo/locale` | 规范化语言和欢迎文案 |
| `GET /demo/error` | 商品编号占位参数及业务异常文案，HTTP 400 |
| `POST /demo/validate` | 商品名称非空校验；通过时原样返回表单 |

入口类：`business-server/src/main/java/com/xx/i18n/business/DemoController.java`。

```bash
# 在 study-i18n 目录构建并启动
mvn clean package
bash scripts/run.sh

# 在另一个终端验证
curl -H 'X-Language: en-US' http://127.0.0.1:18082/demo/locale
curl -H 'X-Language: en-US' http://127.0.0.1:18082/demo/error
curl -H 'X-Language: en-US' -H 'Content-Type: application/json' \
  -d '{"name":""}' http://127.0.0.1:18082/demo/validate
```

预期依次为 `language=en-US`、`Product 99 does not exist`、`Product name is required`。

静态文案来自 properties；本阶段不会自动翻译任意业务响应字段，也不发起远程调用。

语言解析保留原项目的多值头处理规则（取第一项），没有实现完整 Accept-Language 权重排序。

## 阶段边界

第一阶段已验收。当前已新增第二阶段响应翻译组件，继续学习见 [第二阶段：响应字段翻译](02-response.md)。第三阶段第一步已实现，见 [内存翻译中心](03-translation-center.md)。
