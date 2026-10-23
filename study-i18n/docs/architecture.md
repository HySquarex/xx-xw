# 国际化整体实现总结

本示例以参考项目第二版为基础，完成了“请求语言解析 → 静态消息国际化 / 动态响应翻译 → Feign 中心调用 → 阿里云 → 译文回填”的基本闭环。只支持 en_US、zh_CN、zh_TW，采用 Java 21、Spring Boot 3.5.9。

动态翻译默认使用真实远程引擎；生产代码不再包含演示词典。本文记录 4.2 完成后的实际实现，历史分步文档用于解释演进过程。

## 模块职责

| 模块 | 负责什么 | 不负责什么 |
|---|---|---|
| i18n-common | CommonResult、BusinessException | 不解析语言、不调用翻译 API |
| i18n-starter | Locale 解析与上下文、MessageSource、Validator、异常处理、HTTP 日志、Feign 语言透传 | 不扫描动态字段 |
| i18n-response-starter | 注解识别、字段收集、哈希去重、TranslationEngine SPI、JSON 副本回填 | 不绑定 Feign、阿里云或数据库 |
| translation-api | 共享请求/响应 DTO、校验资源、TranslationApi 声明 | 不包含中心业务实现 |
| translation-client | 远程引擎、Feign 注册、协议适配、远程失败返回空结果 | 不保存译文、不持有阿里云凭据 |
| business-server | 示例 Controller、VO 和业务文案、中心地址配置 | 不直接调用阿里云 |
| translation-server | 人工译文维护、查询、缺失项翻译、阿里云适配、内存存储 | 不依赖响应翻译 starter 或 translation-client |

business-server → translation-client → translation-api / i18n-response-starter → i18n-starter → i18n-common。translation-server → translation-api / i18n-starter。两端通过 HTTP 连接，彼此不依赖对方可执行 JAR。

## 架构图

实线表示运行时调用，虚线表示共享契约或语言上下文。

```mermaid
flowchart TB
    User[调用方]
    Contract[translation-api：DTO 与 Feign 接口]
    subgraph Biz[业务服务 business-server]
        Filter[i18n-starter：语言 Filter 与 LocaleResolver]
        Locale[当前请求 Locale]
        Static[MessageSource / Validator / 异常处理]
        Controller[业务 Controller]
        Advice[i18n-response-starter：ResponseBodyAdvice]
        Collect[收集 TextSlot / SHA-256 去重]
        Remote[translation-client：RemoteTranslationEngine]
        Feign[TranslationApi Feign 代理与语言拦截器]
        Fill[JSON 副本回填 / HTTP 转换器]
        Filter --> Controller --> Advice --> Collect --> Remote --> Feign
        Filter -.-> Locale
        Locale -.-> Static
        Locale -.-> Advice
        Locale -.-> Feign
        Controller --> Static
        Collect --> Fill
    end
    subgraph Center[翻译中心 translation-server]
        Entry[语言 Filter / 校验 / TranslationController]
        Engine[CenterTranslationEngine]
        Store[(InMemoryTranslationStore)]
        Provider[AliyunTranslationProvider]
        Entry --> Engine
        Engine -->|先查已有译文| Store
        Engine -->|仅翻译缺失项| Provider
        Engine -->|成功后 putIfAbsent| Store
    end
    Aliyun[阿里云 TranslateGeneral]
    User --> Filter
    Feign -->|HTTP POST /translations/translate| Entry
    Provider --> Aliyun
    Engine -->|hash 到译文映射| Remote
    Remote --> Fill
    Fill --> User
    Contract -.-> Feign
    Contract -.-> Entry
```

图中“收集 → 回填”包含无待译文本时直接返回的路径。正常有文本时，先等待引擎结果再回填。只查已有译文的 /translations/query 不会触发供应商。

## 一次商品请求的调用流程图

以 `GET /demo/products`、`X-Language: en_US` 为例。

```mermaid
sequenceDiagram
    participant U as 调用方
    participant F as LocaleContextFilter
    participant C as Controller / MVC
    participant A as ResponseBodyAdvice
    participant T as ResponseTranslator
    participant R as RemoteTranslationEngine
    participant H as Feign / 语言拦截器
    participant S as 翻译中心
    participant M as 内存译文
    participant P as 阿里云
    U->>F: HTTP 请求，X-Language=en_US
    F->>F: 解析 Locale，设置项目与 Spring 上下文
    F->>C: 放行，MVC LocaleResolver 使用同一解析规则
    C-->>A: CommonResult 商品列表
    A->>A: 检查注解、转换器、目标语言
    A->>T: 创建 JSON 副本并翻译
    T->>T: 收集 TextSlot，按原文 SHA-256 去重
    T->>R: texts + source=zh_CN + target=en_US + scene
    R->>H: TranslationApi.translate
    H->>S: POST /translations/translate，Accept-Language=en-US
    S->>S: 解析语言与校验 DTO
    S->>M: 查询语言方向、场景、hash
    M-->>S: 已有译文
    opt 存在缺失文本且启用供应商
        loop 每条缺失原文
            S->>P: TranslateGeneral，zh 到 en，Scene=general
            P-->>S: 成功译文或失败
        end
        S->>M: 只写成功项，不覆盖已存在记录
    end
    alt 收到可用中心响应
        S-->>H: CommonResult，data.translations
        H-->>R: Java 响应对象
        R-->>T: TranslationResult，可为部分映射
    else Feign 失败或中心响应不可用
        H-->>R: 异常或错误结果
        R-->>T: 空映射
    end
    T->>T: 按 hash 查译文，非空白才写回槽位
    T-->>A: 已翻译或保留原文的 JSON 副本
    A-->>C: 匹配转换器的返回对象
    C-->>F: 写出响应，HTTP 日志记录结果
    F->>F: finally 清理两个语言上下文
    F-->>U: 业务响应
```

Spring 的 HttpMessageConverter 负责把 Java 返回值写成 HTTP 正文。ResponseBodyAdvice 在写出前处理对象；Filter 在整个请求处理完成后清理上下文。统一日志 Filter 位于语言 Filter 外层，上图把日志收尾合并在响应写出说明中。

## 语言信息如何流动

请求头优先级是自定义 X-Language → Accept-Language → zh_CN。头中下划线和连字符形式都可解析，最终使用统一 Locale。只有三种支持语言；正文 DTO 的 source/target 则严格要求三种下划线代码。

- LocaleContextFilter 设置当前线程的项目上下文和 Spring 上下文，并在 finally 清理。
- LocaleResolver 让 DispatcherServlet 和 Bean Validation 继续使用相同规则，避免 MVC 重建上下文后语言改变。
- FeignLocaleInterceptor 从当前上下文生成标准 Accept-Language，不需要每个远程方法手工携带语言参数。
- 自动响应翻译的目标语言来自上下文；原文语言当前固定 zh_CN。
- 直接调用中心或独立远程演示入口时，正文 target 决定翻译方向，头语言决定校验/错误语言。二者可以不同。
- 供应商边界才把 zh_CN/en_US/zh_TW 转成 zh/en/zh-tw，避免厂商代码侵入业务协议。

当前远程调用同步执行，因此语言拦截器读取同一请求线程的上下文；如果以后改成线程池，必须重新处理上下文传递与清理。

## 静态文案与动态翻译

固定文案不经过机器翻译：MessageSource 按 key 和 Locale 查 properties；Validator 使用这个 MessageSource；业务异常携带资源 key 和占位参数，由全局异常处理器解析。

Basename 是一组资源文件的基础名称。global、errors、validation、literal 按职责组织，不是语言类别；每组都有三种语言文件。MergedPropertiesMessageSource 合并不同模块内同 basename 的资源，使 API 模块的校验文案与业务文案都可读取。

动态文案走另一路：接口标注 I18nResponse，字段标注 I18nField，响应组件才收集这些值。这样商品 code 即使含中文也保持原值，价格和 URL 不参与翻译。

## 三种响应形态

| 返回值 | 声明 | 写出形式 |
|---|---|---|
| 商品对象或列表 | I18nResponse 默认 ANNOTATED_FIELDS + I18nField | JSON，只有声明字段回填 |
| CommonResult&lt;String&gt; | I18nResponse(mode=DATA_TEXT) | JSON，仅 data 字符串翻译，msg 等不翻译 |
| 裸 String | I18nResponse(mode=DATA_TEXT) | 原字符串转换器写纯文本，不强行套 JSON |

简体中文、无接口翻译注解、无待译文本会跳过翻译；JsonView 和 MappingJacksonValue 等视图/过滤包装继续交给原转换器。裸 String 在内部临时放入 data 容器以复用槽位写回，返回前取出字符串，不改变对外格式。

原对象与 JSON 副本分离，多个语言请求不会因为上一次翻译修改业务对象而互相污染。重复文本只请求一次，同一文本的多个槽位分别写回。

## 译文的身份与复用

中心键为 `(source, target, scene, SHA-256(原文))`。原文空格不自动裁剪。scene 用于业务隔离，例如 business.product；供应商 Scene 固定 general，两者语义不同。

收集阶段保留 `hash → 原文`，中心返回 `hash → 译文`，客户端回填不依赖返回 map 的顺序。供应商逐条调用，也不依赖模型保留批量标记。

人工 PUT 可以覆盖记录；机器结果只通过 putIfAbsent 写入尚不存在的记录，避免覆盖请求期间新增的人工译文。该规则不是原项目完整的人工锁定/版本管理体系；当前并未保存译文来源或 locked 字段。

中心未持久化，重启后内容消失。没有业务端译文缓存，所以在中心维护译文后，下次业务请求能直接读到新值。中心并发冷缓存仍可能重复调用供应商，putIfAbsent 只保护写入，不合并进行中的请求。

## 失败时为什么还能返回业务数据

RemoteTranslationEngine 把已知远程失败变成空映射；ResponseTranslator 只有拿到非空白译文时才执行槽位 writer。空结果意味着“不替换”，而不是把字段写成空串。部分结果则只替换成功项。

直接翻译演示接口仍以 502 表示翻译服务调用失败；自动响应翻译属于附加处理，不改变成功业务响应的 HTTP 状态。意外转换异常由 Advice 返回原始对象兜底。

这个设计保护业务可用性，不保证一定获得目标语言。并且超时返回原文并不保证远端已经停止处理或不会产生 API 费用。

## 实际完成范围与阅读顺序

已完成：三语言静态文案、异常与参数校验、请求上下文、字段与文本响应翻译、共享 API、Feign 语言透传、真实阿里云、人工译文维护、内存复用、失败保留原文。

建议按以下顺序阅读：

1. ProductController 的注解与 ProductVO 的字段声明。
2. I18nResponseBodyAdvice → ResponseTranslator → AnnotationPathCollector/TextSlot。
3. RemoteTranslationEngine → TranslationApi → FeignLocaleInterceptor。
4. TranslationController → CenterTranslationEngine → InMemoryTranslationStore / AliyunTranslationProvider。
5. I18nAutoConfiguration 与 TranslationClientAutoConfiguration，理解 Bean 怎样装配。

[实现入口说明](06-remote-engine.md) · [第一版/第二版/本例对比](version-comparison.md) · [实际验证记录](verification-remote.md)

当前未移植持久化、完整人工锁定管理、分批总预算、请求单飞合并和并发隔离。集合收集仍依赖对象迭代与 Jackson 默认序列化结果相对应；自定义序列化器重新排序、改形或并发修改集合可能破坏这个对应关系。此前约定不改造这部分，此限制继续保留。
