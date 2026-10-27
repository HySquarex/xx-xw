# 国际化示例：基本功能闭环已完成（4.2）

只支持 en_US、zh_CN、zh_TW，使用 Java 21 / Spring Boot 3.5.9。当前已接通自动响应翻译、Feign、独立翻译中心和真实阿里云，译文保存在中心进程内存中。

优先阅读：**[整体实现总结、架构图与调用流程图](docs/architecture.md)** · **[参考项目第一版 / 第二版 / 本例对比](docs/version-comparison.md)**。

## 七个模块

| 模块 | 职责 |
|---|---|
| i18n-common | 统一响应、资源键业务异常 |
| i18n-starter | 请求语言、静态文案、Validator、异常处理、HTTP 日志、Feign 语言透传 |
| i18n-response-starter | 响应注解、字段收集、去重、引擎 SPI、JSON 副本回填 |
| translation-api | 共享批量 DTO、校验资源、Feign 接口 |
| translation-client | 默认远程翻译引擎、Feign 注册、远程失败降级 |
| business-server | 商品、包装字符串、裸字符串等业务示例 |
| translation-server | 人工译文维护、已有译文查询、阿里云真实翻译、内存存储 |

业务服务引入 translation-client 即可接入远程引擎，已删除 DemoTranslationEngine。中心不依赖客户端模块，不会循环调用自身。无需服务注册中心，业务端 URL 默认 http://127.0.0.1:18083。

## 构建与启动

确保 `java -version` 和 `mvn -version` 都使用 **JDK 21**，父项目的 Lombok 不适合默认 JDK 25。本次新增模块并删除旧引擎，使用 clean 清理旧 class：

```bash
cd /Users/hyy/personal/code/study_group/study-i18n
mvn clean package
```

终端一：启动中心。应用自动读取本机 Git 忽略的 `.run/aliyun.env`（权限 600）。IDEA 直接运行 `TranslationApplication` 也会加载；工作目录支持 `study_group`、`study-i18n` 或 `translation-server`。

```bash
bash scripts/run-translation.sh
```

当前配置默认启用阿里云，启用时必须提供凭据。只需维护和查询人工译文时，设置环境变量 `ALIYUN_TRANSLATION_ENABLED=false`；缺失译文不会被演示词典补齐。

终端二：启动业务服务。

```bash
bash scripts/run.sh
# 中心地址变更时：
# TRANSLATION_SERVER_URL=http://127.0.0.1:19083 bash scripts/run.sh
```

中心和业务默认分别监听本机 18083 / 18082，可用 TRANSLATION_PORT / BUSINESS_PORT 改端口。业务端不需要阿里云密钥。Ctrl+C 停止各进程，中心译文随进程退出丢失。

## 观察完整链路

```bash
# 静态文案：查 properties，不调用机器翻译
curl -H 'X-Language: en_US' http://127.0.0.1:18082/demo/locale

# 商品名、描述、标签自动从中心取得译文；未标注的 code、金额、URL 保持原值
curl -H 'X-Language: en_US' http://127.0.0.1:18082/demo/products

# CommonResult<String>：只翻译 data
curl -H 'X-Language: en_US' http://127.0.0.1:18082/demo/products/text

# 裸 String：翻译后保持 text/plain
curl -H 'X-Language: zh_TW' http://127.0.0.1:18082/demo/products/text/raw

# 简体中文或无注解：不调用中心
curl -H 'X-Language: zh_CN' http://127.0.0.1:18082/demo/products
curl -H 'X-Language: en_US' http://127.0.0.1:18082/demo/products/plain
```

首次未命中会调用阿里云，同一语言方向、场景和原文的后续请求复用内存译文。机器译文措辞可能变化，不保证等于旧演示词典。`/demo/products/unknown` 使用新原文演示缺失项：供应商开启时可生成译文，关闭且未录入时保留原文。

想观察人工维护效果，可直接写入中心，然后再次请求商品接口：

```bash
curl -X PUT http://127.0.0.1:18083/translations \
  -H 'Content-Type: application/json' \
  -d '{"text":"健康茶","source":"zh_CN","target":"en_US","scene":"business.product","translation":"Manual Wellness Tea"}'
```

此后英文商品 name 为 Manual Wellness Tea，code 仍为健康茶。修改人工译文后下一次请求立即可见，机器结果不覆盖已有记录。

## 中心和远程演示接口

- `PUT /translations`：人工录入或覆盖译文。
- `POST /translations/query`：只读查询，不请求阿里云。
- `POST /translations/translate`：先查已有译文，再补齐缺失项。
- 业务 `POST /demo/translation/remote`：直接演示 Feign 调用上述中心翻译接口。

```bash
curl http://127.0.0.1:18082/demo/translation/remote \
  -H 'Content-Type: application/json' -H 'X-Language: zh_TW' \
  -d '{"texts":["健康茶"],"source":"zh_CN","target":"en_US","scene":"business.product"}'
```

正文 source/target 严格使用三种下划线语言码，头语言只决定语言上下文与错误文案；上述例子译文仍为英文。自动响应翻译则根据请求语言决定目标语言。

中心不可用时，显式远程演示接口返回 502；商品等自动响应翻译保留原文，业务成功响应保持成功。已有部分译文时只回填成功项，空白或缺失不清空字段。

## 验证

```bash
python3 scripts/verify.py              # 双服务自动响应翻译，42项，关闭供应商
python3 scripts/verify_feign.py        # 直接Feign通路，31项，关闭供应商
python3 scripts/verify_translation.py  # 中心维护和边界，原有47项

# 加载本机凭据后可选执行，会调用真实计费 API：
python3 scripts/verify.py --live       # 自动响应闭环，正常4次API请求
```

脚本自动启动临时端口的真实服务并清理进程；普通模式通过人工录入中心数据测试，不使用生产模拟引擎。报告和日志位于 `.run/`。本次真实结果见 [4.2 验证记录](docs/verification-remote.md)。

原有 `verify_aliyun.py` 可单独验证中心供应商，`verify_feign.py --live` 可单独验证显式远程入口；这些检查无需每次全部重跑。

## 分步学习文档

1. [语言上下文与静态文案](docs/01-language.md)
2. [响应翻译与槽位](docs/02-response.md)
3. [内存翻译中心](docs/03-translation-center.md)
4. [真实阿里云适配](docs/04-aliyun-provider.md)
5. [Feign 通路](docs/05-feign.md)
6. [远程引擎与自动响应闭环](docs/06-remote-engine.md)

阶段文档保留当时设计；当前实现以本文和 [整体总结](docs/architecture.md) 为准。历史验收记录继续保留。

## 后续范围

基本功能先停在这里，持久化按约定延后。当前尚未移植原项目的分批总预算、单飞合并、中心并发隔离、完整人工锁定管理；也未增加网关与注册中心。大批量请求可能超过 Feign 读取超时，并发冷缓存可能重复产生费用。
