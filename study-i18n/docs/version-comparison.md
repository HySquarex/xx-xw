# 参考项目第一版、第二版与本示例对比

核对日期：2026-10-23。结论来自参考项目当前工作树中的实际 Java 代码；没有通过 Git 历史重建每一次上线版本，也没有对参考项目做故障复现或压力测试。下面的性能与并发问题中，明确区分了代码事实和风险推断。

## 先确定讨论的两套实现

- **第一版（业务内翻译）**：constitution 模块的 TranslationService、ChineseJsonI18n，以及报告/推荐商品等调用方。它已经经历过改进，有分批、重试、术语表、批量标记校验、报告任务锁与多语言结果复用。
- **第二版（公共组件与中心化）**：i18n / i18n-response starter、System 翻译中心、system-i18n-client 远程引擎。它包含本地 Provider/Store 组件，也支持让业务通过客户端统一调用中心。
- **本示例（4.2）**：按第二版分层复刻核心链路，限定三种语言，使用独立内存中心和真实阿里云，额外支持 CommonResult<String> 与裸 String 的 DATA_TEXT 模式。

DESIGN.md、SPEC.md 中的“V1.0”是文档版本号，不用它判断是哪一套代码。参考项目目前仍保留两条实现链，不代表旧业务已经全部迁移到第二版。

## 主要问题怎样被解决

| 维度 | 第一版实际做法与问题 | 第二版的处理 | 本示例的处理与边界 |
|---|---|---|---|
| 接入侵入性 | 调用方判断语言、拼 JSON、调用服务、解析译文并写回；不同入口重复组织这些步骤 | ResponseBodyAdvice + 注解在响应写出前统一处理，TranslationEngine 作为扩展点 | 同样复用 Advice、收集器和引擎；本次只新增远程适配，没有改写字段回填流程 |
| 翻译范围 | 扫描传入 JSON 内含中文的字符串，默认跳过 key 和 URL；仅“含中文”不能代表业务上允许翻译，调用方补排除/恢复逻辑 | PATH 模式结合 I18nField 与显式 paths，提供 I18nIgnore；保留 SCAN 作为可选模式 | 默认仅标注字段，另有明确的 DATA_TEXT；没有开放全量 SCAN。中文商品 code 保持原值 |
| 返回关联 | 多条文本以哨兵标记拼成一次请求，供应商改写标记会影响解析，需术语表和单条重译补救 | 中心实际固定单条进入供应商路径，规避标记改写；业务批量返回按 key/hash 关联 | 供应商逐条请求，中心返回 hash→译文，不依赖返回顺序；HTTP 仍是一次批量 Feign 调用 |
| 译文复用 | 已有报告结果复用和锁，但 TranslationService 自身不是跨业务的文本级缓存；扫描按出现位置生成 id，重复文本未在该层按 hash 去重 | 引擎去重、TranslationStore、JDBC 持久化，中心统一复用；本实例内 single-flight 合并相同冷缓存请求 | 响应与中心均去重，按语言方向/场景/hash 存内存；没有持久化和 single-flight |
| 失败隔离 | 批次抛异常后 allOf().join() 可导致整个 translationWithTrace 不返回最终成功结果；调用方各自补救，已有部分入口会保留原文或记失败次数 | 中心保留成功子批次、客户端收集部分结果、Advice 可配置返回原文 | 失败项不写回；中心不可达/超时/业务错误等返回空映射，自动业务响应仍保留原文；独立翻译入口维持 502 |
| 耗时与并发 | 使用异步任务，但 join() 没有本次调用的整体 deadline；线程池队列极大，外层与内层复用同池还有饥饿风险 | RPC 专用受限线程池、整体预算；中心信号量、Provider 线程隔离和预算；满载可降级 | 仅同步 Feign 连接/读取超时、SDK 超时与有限重试，没有整体预算、并发隔离、分批与请求合并 |
| 业务与供应商耦合 | 源语言 zh、medical 场景、医疗提示词和术语表写在业务翻译服务，复用于其他项目需要改代码；每次 API 调用创建 Client | Provider/Store SPI、可配置术语与中心统一管理，当前 Provider 使用 TranslateGeneral | 三语言映射集中在 Provider，Scene=general，延迟复用 Client；不内置医疗词典，也未移植质量门和可配置术语表 |
| 人工译文 | 旧链路重点是报告生成/任务结果，并非统一文本运营协议 | JDBC 的 locked 列保护人工锁定译文，提供中心管理能力 | PUT 覆盖人工译文，机器 putIfAbsent 不覆盖已有记录；没有 locked/sourceType/审计历史等完整管理模型 |
| 语言和静态消息 | 老翻译服务自行提取语言码，部分外部错误字符串直接机翻，语言处理散在调用方 | 公共 Locale 上下文、MessageSource、Validator、Feign 拦截器；动态翻译单独处理 | 相同分工，三语言约束明确；请求头语言和正文翻译方向分离，凭据只在中心 |

这张表描述“处理方法”，不表示第二版能够消除所有错误，也不表示本示例已经具备参考项目全部生产治理能力。

## 1. 业务侵入和扫描范围：为什么要有注解与槽位

第一版推荐商品入口需要手工收集 recommendationReasons、序列化成 JSON、调用 TranslationService、反序列化成 Map，再逐个调用 setter。新业务接入时容易复制整段逻辑；回填策略也由调用方自己维护。证据：[V1 Controller 手工翻译与回填](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-module-constitution/zfqh-module-constitution-biz/src/main/java/cn/zhifuqihuang/module/constitution/api/ConstitutionController.java:392)。

扫描工具确实已经跳过对象 key 和 URL，也按位置倒序替换并转义 JSON 字符串，不能简单说“第一版一定会把 JSON 结构翻坏”。它的不足是缺少业务字段语义：商品名称可以翻译，中文商品代码可能不应该翻译，但两者都含中文。报告调用方因此先删除某些字段，翻译后再恢复。证据：[V1 ChineseJsonI18n](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-module-constitution/zfqh-module-constitution-biz/src/main/java/cn/zhifuqihuang/module/constitution/translation/ChineseJsonI18n.java:88)、[V1 报告排除字段](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-module-constitution/zfqh-module-constitution-biz/src/main/java/cn/zhifuqihuang/module/constitution/service/impl/ReportModuleServiceImpl.java:325)。

第二版把默认选择范围变成字段/路径声明，并将“文本所在位置”抽象成 TextSlot。当前示例只保留明确标注与 DATA_TEXT，代码和价格等字段没有声明就不会被选中。对象先序列化成副本，writer 只修改副本，避免翻译直接污染原业务对象。

需要保留一个限制：注解收集器仍同时遍历 Java 对象和 JSON。集合按迭代位置对应，Map 按键对应；默认 Jackson 序列化且集合未变化时通常一致，自定义重排、改形或并发修改可能不一致。参考第二版也有这一位置对应方式，本示例按之前约定未改造。证据：[V2 集合槽位收集](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-framework/zfqh-spring-boot-starter-i18n-response/src/main/java/cn/zhifuqihuang/framework/i18n/response/core/AnnotationPathCollector.java:106)。

## 2. 批量标记：为什么中心接口批量、供应商却单条

第一版将 `__ZFQH_TK_t0001__` 一类标记与文本拼接，再依赖译文中的标记切回各项。代码已经对标记的改写做正则兼容，也在结果无效时尝试术语表和单条重译。它不是没有防护，而是仍依赖供应商保留一段并非自然语言的协议。证据：[V1 TranslationService](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-module-constitution/zfqh-module-constitution-biz/src/main/java/cn/zhifuqihuang/module/constitution/translation/TranslationService.java:83)，其中 buildBatchTranslationText / parseBatchTranslationText / resolveItemTranslation 构成这条链路。

参考第二版的 Provider 仍保留批量能力，但**实际 System 中心固定每次只传一条文本**，代码注释直接说明供应商会改写批量分隔标记。不要只读 Provider 就误以为当前中心依靠标记批量翻译。证据：[V2 中心单条供应商调用](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-module-system/zfqh-module-system-biz/src/main/java/cn/zhifuqihuang/module/system/service/i18n/I18nTranslationServiceImpl.java:128)。

本示例沿用单条供应商路径，因此同一响应内的三个唯一文本会产生一次 Feign 批量请求，但首次缺失时可能产生三次阿里云调用。中心返回哈希映射，再由本地槽位匹配，不依赖译文排序。代价是单条调用的网络开销，需靠文本复用和后续预算控制平衡。

## 3. 失败策略：从各业务补救到统一保留原文

第一版的 resolveItemTranslation 在批量、术语表、单条三种路径都失败时会抛异常；translateBatchOrThrow 将其包装；allOf().join() 任一子任务失败后整次调用可能无法返回已成功部分的最终 JSON。这个风险来自控制流，不代表线上每次失败都会丢失所有已有持久化报告。

旧调用方确实已有降级，例如推荐商品 catch 后不回填，报告入口记录失败次数；不能说它“完全没有失败兜底”。问题是这些约定分散在业务里，且失败粒度可能扩大。证据：[V1 TranslationService](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-module-constitution/zfqh-module-constitution-biz/src/main/java/cn/zhifuqihuang/module/constitution/translation/TranslationService.java:83)、[V1 Controller 手工翻译与回填](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-module-constitution/zfqh-module-constitution-biz/src/main/java/cn/zhifuqihuang/module/constitution/api/ConstitutionController.java:392)、[V1 报告任务、锁和结果复用](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-module-constitution/zfqh-module-constitution-biz/src/main/java/cn/zhifuqihuang/module/constitution/service/impl/ReportModuleServiceImpl.java:255)。

第二版把失败隔离放到中心子批次、远程引擎与响应 Advice。当前示例保留这一核心语义：中心逐条保留成功项；远程错误变成空映射；空白和缺失不触发 writer。HTTP 状态和原响应形态都保持，只有可用译文会替换对应字段。

## 4. 并发和等待：异步并不等于耗时可控

当前旧代码的 translationTask 线程池配置了 `Integer.MAX_VALUE` 队列，TranslationService 又在该池提交子批次后 join 等待。报告部分入口也把外层任务提交到同一个 translationTask 池。证据：[V1 线程池队列](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-module-constitution/zfqh-module-constitution-biz/src/main/java/cn/zhifuqihuang/module/constitution/config/ThreadPoolConfig.java:113)、[V1 外层翻译任务提交](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-module-constitution/zfqh-module-constitution-biz/src/main/java/cn/zhifuqihuang/module/constitution/service/impl/ReportModuleServiceImpl.java:212)、[V1 TranslationService](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-module-constitution/zfqh-module-constitution-biz/src/main/java/cn/zhifuqihuang/module/constitution/translation/TranslationService.java:83)。

**由代码推断的条件性风险**：如果同池工作线程全部被外层任务占用并等待内层任务，内层任务可能一直排队，造成线程饥饿；庞大队列也会放大排队延迟和内存压力。本次没有复现该场景，不能把它写成已发生的生产事故。SDK 仍可能有自身默认超时，但这里没有统一的请求总预算来限制整个 join 等待。

第二版的远程调用专用线程池使用 SynchronousQueue，配合整体 deadline；中心再用信号量与 Provider 受限执行器控制负载。它缓解这类同池嵌套与无界排队问题。证据：[V2 SystemRemoteTranslationEngine](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-module-system/zfqh-module-system-i18n-client/src/main/java/cn/zhifuqihuang/module/system/i18n/client/SystemRemoteTranslationEngine.java:37)、[V2 LocalTranslationEngine](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-framework/zfqh-spring-boot-starter-i18n-response/src/main/java/cn/zhifuqihuang/framework/i18n/response/core/LocalTranslationEngine.java:70)。

本示例没有嵌套线程池路径，采用同步 Feign，避免了上述具体结构，但会占用 Servlet 请求线程；只设置连接/读取超时并不等于具备完整并发治理，也不保证取消已经在中心运行的 API 请求。不能把我们的简化实现描述成在这一点上全面优于第二版。

## 5. 缓存与持久化：不要把旧版说成“完全没有缓存”

旧报告服务有 Redisson 锁、hasCompletedMultilingualModule 判断、多语言结果保存和失效处理。这些保护的是报告/组件任务结果。TranslationService 的文本扫描与批次中没有统一文本 hash 缓存，难以让另一个业务里的相同文本自动复用。证据：[V1 报告任务、锁和结果复用](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-module-constitution/zfqh-module-constitution-biz/src/main/java/cn/zhifuqihuang/module/constitution/service/impl/ReportModuleServiceImpl.java:255)。

第二版把文本去重与存储抽成公共能力，JDBC 根据目标语言、scene、source_hash 查询，并用 locked 保留人工锁定结果。当前中心限定源语言为 zh_CN，因此不要把它的 JDBC 键误写成已经包含任意 source 的四元组。LocalTranslationEngine 的 single-flight 是**本实例内**合并，不是分布式锁。证据：[V2 JdbcTranslationStore](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-framework/zfqh-spring-boot-starter-i18n-response/src/main/java/cn/zhifuqihuang/framework/i18n/response/store/JdbcTranslationStore.java:39)、[V2 LocalTranslationEngine](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-framework/zfqh-spring-boot-starter-i18n-response/src/main/java/cn/zhifuqihuang/framework/i18n/response/core/LocalTranslationEngine.java:70)。

本示例实际键是 source + target + scene + hash，可区分三语言方向；只用 ConcurrentHashMap，机器写入使用 putIfAbsent。它解决本进程里的重复查询和覆盖问题，但没有持久化，也不能阻止并发未命中时重复调用阿里云。

## 6. 哪些能力是当前示例特有或暂未搬入

本例显式提供 DATA_TEXT，支持 CommonResult<String> 和 StringHttpMessageConverter 写出的裸字符串。当前参考第二版 Advice 的 supports 仅接受 Jackson 转换器；其 SCAN/paths 有另外的字符串处理能力，不能笼统说“第二版任何字符串都不支持”，但不能直接覆盖普通 String 转换器的裸文本返回。证据：[V2 ResponseBodyAdvice](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-framework/zfqh-spring-boot-starter-i18n-response/src/main/java/cn/zhifuqihuang/framework/i18n/response/web/I18nResponseBodyAdvice.java:80)。

本例没有原项目的 PATH 表达式、SCAN、I18nIgnore、语言白黑名单、独立于静态 starter 的动态组件运行方式，也没有术语质量门、JDBC 持久化、人工 locked、分批总预算、单飞合并和中心限流隔离。当前过滤 JsonView/MappingJacksonValue 的做法是保留原转换语义，不是支持对所有自定义序列化结果自动翻译。

当前供应商使用 TranslateGeneral，源/目标代码在边界映射，和参考项目当前 Provider 保持一致。第一版业务链使用 medical 场景的 TranslateRequest，这不意味着 API 本身错误，而是业务特定选择不适合原样内置到通用组件。证据：[V2 TranslateGeneral 构造](/Users/hyy/work/zfqh/code/zfqh-system/zfqh-framework/zfqh-spring-boot-starter-i18n-response/src/main/java/cn/zhifuqihuang/framework/i18n/response/provider/AliyunTranslationProvider.java:355)。

## 结论

第一版适合围绕特定报告/商品业务完成翻译，许多可靠性措施已经存在；主要问题是接入逻辑、字段选择、供应商细节和任务管理与业务耦合，复用与治理粒度不一致。

第二版把这些职责拆成语言基础组件、响应处理、可替换引擎、中心服务、供应商和存储，并加入更明确的耗时与并发边界。本示例复刻了这条基本调用链，保留三种语言和真实 API，同时按学习阶段主动延后存储与生产治理。不能把“基本功能闭环完成”理解成“与参考项目所有能力完全等价”。

[整体架构与调用流程图](architecture.md) · [远程引擎实现](06-remote-engine.md) · [验证记录](verification-remote.md)
