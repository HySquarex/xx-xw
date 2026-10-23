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

当前只实现注解字段这一条路径。原项目的扫描模式、路径规则、缓存选项、中心客户端等后续能力没有提前搬入；TranslationRequest / TranslationResult 也仅保留当前链路需要的数据。收集器使用 Jackson 属性定义，避免简单按 Java 字段名定位时遗漏重命名字段或处理被忽略字段。

## 边界与练习

- 仅支持 en_US、zh_CN、zh_TW，源文本视为简体中文。
- 固定词典只包含三个演示短语；scene 会传入引擎，当前词典不区分场景。
- 标注对象字段本身不会自动翻译整个对象；需要在对象内部的文本字段上标注。
- 只处理 Jackson JSON 对象响应，不处理 String、文件下载或流式响应。
- 使用方法级 JsonView 或 MappingJacksonValue 包装的响应直接放行，避免转换成普通 JSON 树后丢失视图/过滤规则。自定义序列化器改变层次结构等复杂映射不在本阶段支持范围内。
- 保留原对象可以隔离失败；每次需要序列化 JSON 副本。本阶段未做大型响应性能测试。

可以先在 ProductVO 新加一个字符串字段，不加注解观察原文，再加 @I18nField 并在演示词典补上译文，观察完整链路。第二阶段验收后暂停，下一阶段才是翻译中心。
