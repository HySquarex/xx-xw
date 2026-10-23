# 第四阶段第一步：Feign 调用通路

4.2 已把 Feign 注册移到 translation-client 自动配置，并以远程引擎替换生产演示词典。 [整体总结与架构图](architecture.md)。以下保留该阶段的说明。

本步只接通独立演示入口，保留原有 DemoTranslationEngine。学习顺序是先看清两个服务如何通信，再在 4.2 将同一 Feign 客户端交给自动响应翻译组件使用。

## 模块关系

```text
business-server ─┐
                ├─ 依赖 translation-api（普通 JAR）
translation-server ─┘

业务服务 /demo/translation/remote
  → TranslationApi 的 Feign 代理
  → FeignLocaleInterceptor 设置 Accept-Language
  → HTTP POST 中心 /translations/translate
  → 中心 LocaleContextFilter 解析语言
  → TranslationController → CenterTranslationEngine
  → 内存命中，或调用阿里云并写回
  → CommonResult<TranslationQueryResponse> 返回业务端
```

共享模块只有协议和客户端声明，没有中心服务实现。业务端不依赖 translation-server；translation-api 的 OpenFeign 注解依赖为 optional，中心仅使用 DTO，不引入 Feign 运行时。业务端通过 spring-cloud-starter-openfeign 启用客户端，版本由父项目现有 Spring Cloud BOM 管理，本次解析到 OpenFeign 4.3.1。

共享的 TranslationQueryRequest / TranslationQueryResponse 移至 `com.xx.i18n.translation.api.dto`。三个语言的 translation 校验资源也移至 API JAR，已有 MergedPropertiesMessageSource 会合并它们。人工录入 TranslationSaveRequest 仍留在中心，HTTP 路径及 JSON 字段保持兼容。

## 从哪里开始看

1. **TranslationDemoController.translate**：业务入口接收并校验 JSON，记录完整远程请求、调用 `translationApi.translate(request)`、记录中心响应。这是本步的阅读入口。
2. **TranslationApi**：只有一个带 `@FeignClient` 的接口。`@PostMapping` 与 `@RequestBody` 告诉 Feign 要往哪里发送什么数据，不需要手写实现类。
3. **BusinessApplication**：`@EnableFeignClients(clients = TranslationApi.class)` 精确注册这个接口的代理。
4. **FeignLocaleInterceptor.apply**：从 LocaleContextHolder 读取语言，写成标准 Accept-Language；先移除已有同名头，避免追加多个语言值。
5. **I18nAutoConfiguration.FeignConfiguration**：只在类路径存在 Feign 时注册语言拦截器。未引入 Feign 的中心和普通应用照常启动。
6. **中心 TranslationController.translate**：实际接收远程 HTTP 请求，后面的中心引擎与阿里云适配器延续 3.2。

原项目同样在 API 模块声明 Feign 接口，并在 i18n-starter 中注册 FeignLocaleInterceptor。本示例用显式 URL 直连两个本机服务，便于观察通信，不增加注册中心。

服务端继续使用自己的 Controller 映射，共享 DTO；不让 Controller 实现带 `@FeignClient` 的客户端接口。[Spring Cloud OpenFeign 官方说明](https://docs.spring.io/spring-cloud-openfeign/reference/spring-cloud-openfeign.html) 提供了客户端注册、URL、超时及拦截器的配置方式。

## 两种语言信息各管什么

例如请求：

```json
{"texts":["健康茶"],"source":"zh_CN","target":"en_US","scene":"business.product"}
```

同时设置 `X-Language: zh_TW`：

- 业务 Filter 解析当前语言为 zh_TW，Feign 将 `Accept-Language: zh-TW` 发给中心。
- 中心使用繁体语言上下文；响应中的 `X-Language` 也是 zh-TW。
- 正文 target 仍然是 en_US，成功译文依然是英文。

不转发整个入站请求头，也不需要每个 Feign 方法手工传 Locale。当前采用同步调用，拦截器在处理请求的线程里读取语言上下文。脱离 HTTP 请求时，上下文默认简体中文。

## 启动与调用

使用 JDK 21，在 study-i18n 目录先执行 `mvn clean package`。这里 clean 会清理 DTO 迁移前的旧 class 文件。

终端一启动中心：

```bash
# 需要机器翻译时，先加载本机凭据；只用人工译文时可以省略这三行。
set -a
source .run/aliyun.env
set +a
bash scripts/run-translation.sh
```

终端二启动业务服务（无需阿里云凭据）：

```bash
bash scripts/run.sh
# 如中心端口不同：
# TRANSLATION_SERVER_URL=http://127.0.0.1:19083 bash scripts/run.sh
```

终端三先录入一条人工译文，再从业务入口请求。这个例子无需调用阿里云：

```bash
curl -X PUT http://127.0.0.1:18083/translations \
  -H 'Content-Type: application/json' \
  -d '{"text":"健康茶","source":"zh_CN","target":"en_US","scene":"business.product","translation":"Remote Wellness Tea"}'

curl http://127.0.0.1:18082/demo/translation/remote \
  -H 'Content-Type: application/json' \
  -H 'X-Language: zh_TW' \
  -d '{"texts":["健康茶"],"source":"zh_CN","target":"en_US","scene":"business.product"}'
```

返回的 data.translations 以原文 SHA-256 为键，值为 Remote Wellness Tea。启用供应商后，将原文换成未录入的短文本即可观察中心调用阿里云。

## 超时、错误与日志

业务 YAML 中 `spring.cloud.openfeign.client.config.translation-center` 配置 URL、连接超时 1000ms、读取超时 10000ms。沿用 Spring Cloud OpenFeign 默认不重试的行为，避免在中心已有供应商重试之外叠加请求。

非法请求由两端各自 HTTP 边界的 Bean Validation 校验。正常中心响应原样作为业务入口响应，不再次套 CommonResult。连接失败、读取超时或下游非成功 HTTP 状态引起的 FeignException，会记录下游状态/响应正文并转为当前语言的 502。

中心业务返回的“部分译文”仍然是正常结果；关闭供应商或供应商单条失败不等同于 Feign 连接失败。

HTTP 入参、响应由统一过滤器覆盖；Controller 额外记录 Feign 的完整 JSON 业务请求、响应，两个日志分别展示 HTTP 入口与远程调用。自检脚本临时开启该客户端 FULL 日志，用于核对实际发送的 Accept-Language 和中心返回的 X-Language；普通启动不启用 FULL。

中心仍逐条翻译，批量耗时可能超过业务端的 10 秒读取超时。该超时不保证取消中心已开始的翻译。当前示例用于短文本联调，批量预算和并发控制留待实际批量业务接入。

## 验证与本步边界

```bash
python3 scripts/verify_feign.py
# 已加载阿里云凭据时：
python3 scripts/verify_feign.py --live
```

普通模式使用两个真实服务和人工录入的译文，显式关闭供应商；live 模式另加一条真实翻译。两种模式都检查三种语言、请求头优先级、目标语言独立性、共享校验资源和中心离线时的 502，并自动停止进程。

结果见 [4.1 验证记录](verification-feign.md)。本步没有实现 RemoteTranslationEngine，商品、CommonResult<String>、裸 String 的自动翻译仍由演示词典提供；下一步才将这些接口接到真实中心。译文持久化继续延后。
