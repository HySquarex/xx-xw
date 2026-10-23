# 第三阶段第一步：内存翻译中心

以下记录 3.1 实现。4.1 已将批量请求/响应 DTO 和校验资源移至 translation-api，人工录入 DTO 仍在中心。 见 [Feign 通路](05-feign.md)。

本次只完成独立中心的“录入/更新 → 查询已有译文”闭环。服务地址为 `127.0.0.1:18083`，无需数据库、缓存或供应商账号，业务服务暂不调用它。

## 模块与依赖

```text
translation-server → i18n-starter → i18n-common
business-server → i18n-response-starter → i18n-starter
```

中心复用基础 starter 的语言解析、MessageSource、校验、异常处理和请求响应日志。中心没有引入 i18n-response-starter，不注册响应翻译 Advice，也不需要 TranslationEngine Bean，录入的原文和译文不会再次被翻译。

## 从哪里阅读

源代码位于 `translation-server/src/main/java/com/xx/i18n/translation`。

1. `controller/TranslationController`：HTTP 入口。`@Valid @RequestBody` 完成输入校验，统一返回 CommonResult；PUT 保存，POST 批量查询。
2. `dto/TranslationSaveRequest`、`TranslationQueryRequest`：定义正文协议。source、target 只接受 zh_CN/en_US/zh_TW；场景、原文、译文必填。批量列表必须非空，元素也不能是空白或 null。重复原文允许出现。
3. `service/TranslationService.save()`：用 Hutool SHA-256 计算原文标识，把语言、场景、原文哈希和译文交给存储；同键再次保存时覆盖旧值。
4. `store/InMemoryTranslationStore`：ConcurrentHashMap 保存译文。内部 record TranslationKey 将 source、target、scene、textHash 作为四个独立字段，避免拼接分隔符的歧义。单条 put 是原子替换，并发修改同键时以最后生效的写入为准。
5. `service/TranslationService.query()`：先用 LinkedHashSet 去掉重复原文，然后逐条计算哈希并精确查找；只将已命中的结果放到 translations 映射中。没有命中就省略，不提供机器翻译或跨场景回退。
6. `TranslationApplication` 和 `application.yaml`：独立应用入口与本地端口。只扫描中心业务包，基础组件通过 starter 自动配置加载。

同一次批量查询复用相同 source、target 和 scene，所以响应映射只需要用 textHash 作键；跨请求存储时，必须使用完整的四部分复合键。不能在全局存储中只用原文哈希，否则不同语言、场景的译文会互相覆盖。

原文按原样计算 UTF-8 SHA-256，不自动裁剪空格或转大小写。`健康茶` 和 ` 健康茶 ` 是两条不同记录。source 与 target 相同时也只返回显式录入内容，没有自动回填原文的特殊规则。

## 启动与手动验收

```bash
cd /Users/hyy/personal/code/study_group/study-i18n
mvn package
bash scripts/run-translation.sh
```

在另一个终端录入：

```bash
curl -X PUT http://127.0.0.1:18083/translations \
  -H 'Content-Type: application/json' \
  -d '{"text":"健康茶","source":"zh_CN","target":"en_US","scene":"business.product","translation":"Wellness Tea"}'
```

成功返回 `code=0`，data 为刚刚保存的内容。再次使用相同原文、语言和场景发送新的 translation，就更新该条记录。

查询：

```bash
curl http://127.0.0.1:18083/translations/query \
  -H 'Content-Type: application/json' \
  -d '{"texts":["健康茶","健康茶","未录入"],"source":"zh_CN","target":"en_US","scene":"business.product"}'
```

`data.translations` 只有一条记录：健康茶的原文哈希对应 Wellness Tea。重复文本不会产生重复项，未录入文本不返回译文。将 target 改为 zh_TW 或 scene 改为 business.order，会查不到刚才的英文商品译文，需要分别录入。

`X-Language` 控制校验错误的显示语言，正文 target 决定查询哪种译文。正文语言码不使用请求头的宽松解析和默认回退，非法值直接返回 HTTP 400，避免把错误语言的译文保存到其他语种下。

## 与原项目 V2 的关系

原项目将批量翻译 API、人工译文管理、业务服务与存储分层。本步骤保留这一方向以及场景、语言和原文哈希的语义；请求使用前两阶段 SPI 已有的 texts/source/target/scene 字段，响应使用 translations 映射，便于之后接入。

当前把 API DTO 留在中心模块，尚未拆共享 Feign API。没有引入原项目的数据库表、供应商、人工锁定、分页、缓存或鉴权体系；中心默认仅监听本机，用于学习。后续需要对外部署时再结合实际接入方式完善访问控制。

## 日志与阶段边界

已有 RequestResponseLogFilter 记录完整 HTTP 请求与响应正文。服务额外记录新增/更新动作、复合键信息，以及查询数量、去重数量、命中和缺失数量。

内存存储是当前进程的数据源，不是数据库之上的缓存。启动为空，重启丢失，多个中心进程不共享数据；批量查询不承诺并发更新下的整体快照。业务服务仍查询本地演示词典，中心修改暂时不会影响它。

运行 `python3 scripts/verify_translation.py` 可验收中心；运行 `python3 scripts/verify.py` 可回归原业务服务。具体结果见 [3.1 验证记录](verification-center.md)。

本步验收并讲解后暂停。后续再逐步增加持久化、缓存和 Feign 调用。
