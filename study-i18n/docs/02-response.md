# 第二阶段：响应字段翻译

这一阶段解决的是：Controller 返回的商品名称、描述和标签，如何按照请求语言翻译。静态错误文案仍由第一阶段的 MessageSource 处理。

## 先看运行效果

启动方式见 [README](../README.md)。依次请求 `/demo/products`，分别传入 `X-Language: zh_CN`、`en_US`、`zh_TW`。

| 字段 | 简体中文 | 英文 | 繁体中文 |
|---|---|---|---|
| name | 健康茶 | Wellness Tea | 健康茶 |
| description | 帮助保持健康 | Helps maintain health | 幫助保持健康 |
| tags 的元素 | 精选商品 | Selected product | 精選商品 |
| code（未标注） | 健康茶 | 健康茶 | 健康茶 |

商品列表刻意放入同一个商品对象两次，标签也重复两次：返回的每个位置都要翻译，但送给引擎的原文只有三条。日志可以看到 `slots=8 unique=3 translated=8`（英文与繁体请求）。简体中文请求直接放行，不调用引擎。

## 入口与阅读顺序

建议先读 `business-server/src/main/java/com/xx/i18n/business/ProductController.java` 的 `products()`，再沿下面顺序看。所有路径均相对于 `study-i18n`。

1. **ProductController / ProductVO：声明翻译范围。** 方法或 Controller 类上的 `@I18nResponse` 启用响应翻译，`scene` 表示业务场景；VO 字段上的 `@I18nField` 声明要翻译的字符串或字符串集合。两者配合使用，单独标注 VO 不会自动触发。
2. **I18nResponseBodyAdvice：在写出响应前进入。** 位于新 starter 的 `web` 包。Controller 方法已执行完，MVC 已拿到返回对象，在 Jackson 转换器写入 HTTP 响应前调用 Advice。它读取第一阶段的语言上下文，简体中文直接返回；其他语言交给翻译器。这里不需要改 Filter 或 Interceptor。
3. **AnnotationPathCollector：记录原文和位置。** 位于 `core` 包。先有一份 Jackson 生成的 JSON 副本，再沿 Java 对象与 JSON 同步遍历，穿过 CommonResult、嵌套对象、集合、数组和字符串键 Map，找到标注字段。每个 `TextSlot` 保存原文和一个写回对应 JSON 位置的操作。字段改名、继承字段、JsonIgnore 按 Jackson 属性信息处理。
4. **ResponseTranslator：组织一次批量翻译。** 位于 `core` 包。以原文 SHA-256 为键去重，然后构造 TranslationRequest，将不重复文本、源语言 zh_CN、目标语言和 scene 交给引擎。相同原文只进入批次一次，但会回填每个出现位置。
5. **TranslationEngine / DemoTranslationEngine：提供译文。** 接口位于 starter 的 `spi` 包，演示实现在业务模块。TranslationResult 保存“原文 SHA-256 → 译文”的 Map；演示实现只查固定的英文/繁体词典。以后接翻译中心时替换引擎，字段收集与回填逻辑可以复用。当前没有远程调用。
6. **回填与返回。** ResponseTranslator 只往 JSON 副本写入非空译文，缺失或空白译文保留原值。Advice 保留 CommonResult 外层类型，其他普通响应返回 JSON 树；整个过程不修改原始业务对象。异常被 Advice 捕获并记录，返回原对象。
7. **I18nResponseAutoConfiguration：装配。** 位于 `config` 包，AutoConfiguration.imports 注册。业务模块引入新 starter 后，它传递引入第一阶段 starter；自动配置组装 ResponseTranslator 和 Advice，业务方提供一个 TranslationEngine Bean。

调用关系：

```text
ProductController.products()
  → CommonResult<List<ProductVO>>
  → I18nResponseBodyAdvice.beforeBodyWrite()
  → ResponseTranslator.translate()
      → AnnotationPathCollector.collect()
      → TranslationEngine.translate() [本阶段是 DemoTranslationEngine]
      → TextSlot.writer() 回填 JSON 副本
  → Jackson 写出 HTTP 响应
```

HTTP 请求和最终响应继续由已有 RequestResponseLogFilter 统一记录；引擎调用的完整 JSON 入参、结果以及文本去重数量由 ResponseTranslator 记录。

## 对照原项目第二次实现

原项目 V2 的响应 starter 位于 `zfqh-framework/zfqh-spring-boot-starter-i18n-response`。本阶段保留其核心分工：响应声明注解、ResponseBodyAdvice、TextSlot 收集、SHA-256 去重、TranslationEngine SPI、译文回填和失败保留原文。

基础实现使用注解字段路径；新增的 DATA_TEXT 模式直接处理 CommonResult 的字符串 data 或裸 String。原项目的扫描模式、路径规则、缓存选项、中心客户端等后续能力没有提前搬入；TranslationRequest / TranslationResult 也仅保留当前链路需要的数据。收集器使用 Jackson 属性定义，避免简单按 Java 字段名定位时遗漏重命名字段或处理被忽略字段。

## CommonResult<String> 与裸 String 直接翻译

对于字符串 data，不需要新建 VO，也不在 CommonResult.data 上添加全局字段注解。接口显式选择直接文本模式：

```java
@GetMapping("/text")
@I18nResponse(scene = "business.product", mode = I18nResponse.Mode.DATA_TEXT)
public CommonResult<String> text() {
    return CommonResult.success("帮助保持健康");
}
```

示例接口为 `GET /demo/products/text`。en_US 返回的 data 为 `Helps maintain health`，zh_TW 为 `幫助保持健康`，zh_CN 保持原文。

| 模式 | 收集范围 |
|---|---|
| ANNOTATED_FIELDS（默认） | 原有 @I18nField 字段，不会翻译普通的字符串 data |
| DATA_TEXT | 翻译裸 String 或 CommonResult 顶层字符串 data，不递归扫描其他字段 |

Advice 把注解中的 scene 和 mode 一起传给 ResponseTranslator。新增 collectSlots 方法选择收集方式：字段模式仍调用 AnnotationPathCollector；DATA_TEXT 为 data 创建一个 TextSlot，写回操作只修改 JSON 副本的 data 属性。之后的去重、引擎调用、缺失译文回退及异常处理完全复用。

方法级注解优先于类级注解：方法单独声明 @I18nResponse 时，其默认模式也是 ANNOTATED_FIELDS，不继承类注解的 DATA_TEXT。

data 为 null、数字、对象或集合时，DATA_TEXT 保持原值且不调用引擎；空白字符串也不会调用引擎。msg、msgKey、msgParams 等外层字段均不翻译。缺失译文保留原文，引擎异常时由 Advice 返回原对象。

DATA_TEXT 同时支持裸 String，例如：

```java
/**
 * 返回国际化商品说明纯文本。
 *
 * @return 按当前语言翻译的商品说明
 */
@GetMapping(value = "/text/raw", produces = "text/plain;charset=UTF-8")
@I18nResponse(scene = "business.product", mode = I18nResponse.Mode.DATA_TEXT)
public String rawText() {
    return "帮助保持健康";
}
```

示例 `GET /demo/products/text/raw` 的英文正文直接是 `Helps maintain health`，不增加 CommonResult 信封或 JSON 引号。

Advice.supports 仅在 DATA_TEXT 模式下额外允许 StringHttpMessageConverter。裸字符串的根 TextNode 不能原地修改，所以翻译器在内存中临时将文本放进 data 容器，复用 TextSlot 和批量引擎逻辑；返回时取出文本节点，Advice 再调用 textValue() 返回真正的 String。这个临时容器不会出现在 HTTP 响应中。

最终格式由 Spring MVC 已选中的转换器决定：字符串转换器直接写文本，Jackson JSON 转换器写合法的 JSON 字符串，包括必要的引号与转义。Advice 不自行拼 JSON，也不更换转换器。DATA_TEXT 把裸 String 当作一整段原文，不解析其中看起来像 JSON 的内容。

默认 ANNOTATED_FIELDS 不翻译裸字符串。两种模式均不修改原始业务对象，原有语言跳过、空值、空白文本、缺失译文和异常回退行为保持不变。

增量验证见 [DATA_TEXT 验证记录](verification-data-text.md) 和 [裸 String 验证记录](verification-raw-text.md)。

## 边界与练习

- 仅支持 en_US、zh_CN、zh_TW，源文本视为简体中文。
- 固定词典只包含三个演示短语；scene 会传入引擎，当前词典不区分场景。
- 标注对象字段本身不会自动翻译整个对象；需要在对象内部的文本字段上标注。
- 字段模式处理 Jackson JSON 对象响应，DATA_TEXT 额外支持字符串转换器；不处理文件下载或流式响应。
- 使用方法级 JsonView 或 MappingJacksonValue 包装的响应直接放行，避免转换成普通 JSON 树后丢失视图/过滤规则。自定义序列化器改变层次结构等复杂映射不在本阶段支持范围内。
- 保留原对象可以隔离失败；每次需要序列化 JSON 副本。本阶段未做大型响应性能测试。

可以先在 ProductVO 新加一个字符串字段，不加注解观察原文，再加 @I18nField 并在演示词典补上译文，观察完整链路。第二阶段已验收；继续学习见 [第三阶段第一步：内存翻译中心](03-translation-center.md)。业务服务与中心的远程接入仍待后续阶段。
