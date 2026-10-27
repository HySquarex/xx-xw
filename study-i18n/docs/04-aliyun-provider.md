# 第三阶段第二步：真实阿里云翻译

4.2 已接通自动响应翻译，当前整体实现见下方链接。 [整体总结与架构图](architecture.md)。以下保留该阶段的说明。

以下记录 3.2 实现。4.1 已增加独立 Feign 演示入口，自动响应翻译引擎尚未替换。 见 [Feign 通路](05-feign.md)。

本步只为独立 translation-server 接入真实供应商。保留三个语言码，仍使用内存；业务服务的 DemoTranslationEngine 暂未替换，下一步通过 Feign 接通。

## 从哪里读

1. `TranslationController.translate`：新增 `POST /translations/translate`，复用已有请求 DTO 和参数校验。
2. `CenterTranslationEngine.translate`：查已有记录、去重、筛选缺失文本、调用供应商、写回内存。
3. `TranslationProvider.translateBatch`：输入原文集合，返回“原文 → 译文”。它与业务响应侧的 TranslationEngine 是不同职责。
4. `AliyunTranslationProvider.translateBatch/translateOne`：映射语言码，逐条调用真实 SDK，处理超时、重试、失败和中断。
5. `InMemoryTranslationStore.putIfAbsent`：机器译文仅填补空记录，不覆盖 API 调用期间录入的人工译文。

```text
POST /translations/translate
  → 查询内存中 source + target + scene + SHA-256 对应的记录
  → 去重并筛选未命中原文
  → AliyunTranslationProvider
  → 阿里云 TranslateGeneral（每条原文一次请求）
  → 成功译文 putIfAbsent 写回内存
  → 合并返回 Map<原文SHA-256, 译文>
```

原来的 `POST /translations/query` 继续只读；`PUT /translations` 继续用于人工录入或覆盖。统一 HTTP 过滤器记录入参和响应，供应商另外记录第三方请求与响应正文，凭据及鉴权请求头不进入日志。

## 与原项目的对应

原项目 V2 的系统中心先查已有译文，再交给供应商补齐缺失项。原供应商虽然包含批量分隔标记能力，但系统中心实际固定按单条调用，以避免供应商改写分隔标记造成结果错配。本示例沿用实际单条调用路径。

| 方面 | 本步实现 |
|---|---|
| SDK | 原版本 alimt20181012 1.5.2、tea-openapi 0.3.6、credentials-java 0.3.12 |
| API | TranslateGeneral，FormatType=text，Scene=general |
| 语言映射 | zh_CN → zh；zh_TW → zh-tw；en_US → en |
| 客户端 | 首次请求延迟创建，volatile + synchronized 双重检查，共享 SDK Client |
| 超时 | 连接 300ms、读取 1200ms，可配置 |
| 重试 | 最多 3 次尝试（含首次）；重试前等待 300ms、600ms；SDK 自动重试关闭 |
| 成功条件 | HTTP 200、业务 Code=200、Data.Translated 非空白 |
| 失败 | 单条失败不影响其他文本，保留已成功的结果；失败项不写内存 |
| 相同语言 | 已有译文优先，未命中时直接返回原文，不请求供应商 |

`business.product` 等是中心隔离译文的业务 scene；阿里云的 Scene 参数固定是 `general`，两者不能混用。

本步未搬入原项目的术语表、语言质量启发式检查、批量分隔标记解析、线程池、单飞合并及总耗时预算。当前顺序处理，单条有超时和有限重试，大批量请求的总耗时会随条数累积；并发未命中同一文本也可能重复请求 API。接入实际批量流量前再补原项目的流量和总耗时控制。

## 配置与凭据

原项目配置前缀是 `zhifuqihuang.i18n-response.aliyun`，三个键是 `access-key-id`、`access-key-secret`、`endpoint`。本项目沿用自己的 `study` 前缀，由 Spring 将以下配置绑定到 AliyunTranslationProperties：

| 本项目配置键（前缀 study.translation.aliyun） | 环境变量 / 默认值 |
|---|---|
| enabled | ALIYUN_TRANSLATION_ENABLED / true（当前配置） |
| access-key-id | ALIBABA_CLOUD_ACCESS_KEY_ID |
| access-key-secret | ALIBABA_CLOUD_ACCESS_KEY_SECRET |
| endpoint | ALIYUN_TRANSLATION_ENDPOINT / mt.cn-hangzhou.aliyuncs.com |
| connect-timeout-millis | YAML 默认 300 |
| read-timeout-millis | YAML 默认 1200 |
| max-attempts | YAML 默认 3 |
| retry-interval-millis | YAML 默认 300 |

启用时缺少凭据会在配置校验阶段阻止启动。关闭时仍可维护和查询人工译文，缺失项不会被虚构译文填充。

本机 `.run/aliyun.env` 已保存用户提供的凭据，Git 忽略并使用 600 权限。复制项目到其他机器时，需要自行创建该文件，不要提交凭据。示例仅包含占位符：

```bash
ALIYUN_TRANSLATION_ENABLED=true
ALIBABA_CLOUD_ACCESS_KEY_ID=填写本机AccessKey_ID
ALIBABA_CLOUD_ACCESS_KEY_SECRET=填写本机AccessKey_Secret
ALIYUN_TRANSLATION_ENDPOINT=mt.cn-hangzhou.aliyuncs.com
```

启动方法（JDK 21）：

```bash
cd /Users/hyy/personal/code/study_group/study-i18n
mvn package
bash scripts/run-translation.sh
```

IDEA 直接运行 `TranslationApplication` 即可。`application.yaml` 通过 `spring.config.import` 把 `.run/aliyun.env` 作为 properties 文件加载，支持工作目录为 `study_group`、`study-i18n` 或 `translation-server`。文件使用普通 `KEY=value` 格式，不加引号、`export` 或 Shell 表达式；它不会作为 Shell 脚本执行。IDEA 中显式配置的同名环境变量优先于文件值，修改文件后需要重启应用。

文件导入是可选的，未找到文件时仍可使用外部环境变量；启用阿里云但缺少凭据时，原有启动校验仍会报错。运行 Python 验证脚本时仍需先执行 `set -a; source .run/aliyun.env; set +a`，因为 Python 脚本读取的是进程环境变量。

服务账号需要开通机器翻译通用版及 `alimt:TranslateGeneral` 权限，见 [阿里云 TranslateGeneral 文档](https://help.aliyun.com/zh/machine-translation/developer-reference/api-alimt-2018-10-12-translategeneral)。API 的单条原文长度上限为 5000，本实现按 Java String.length() 检查，超长项省略；计数方式见 [官方调用 FAQ](https://help.aliyun.com/zh/machine-translation/support/faq-about-api-calls)。

## 调用示例

```bash
curl http://127.0.0.1:18083/translations/translate \
  -H 'Content-Type: application/json' \
  -d '{"texts":["软件开发与数据处理"],"source":"zh_CN","target":"zh_TW","scene":"business.product"}'
```

成功响应是 CommonResult，data.translations 的键为原文 SHA-256。首次请求缺失文本会调用阿里云；同语言方向、同场景、同文本再次请求直接命中内存。更换场景会使用另一条记录。

部分项失败时接口仍返回成功的可用映射，调用方通过缺失的 hash 判断哪些项没有译文。响应翻译侧后续接入时，将继续对缺失项保留原文。

内存译文在进程结束后丢失，重启后再次请求可能再次调用计费 API。真实联调结果与复验命令见 [本步验证记录](verification-aliyun.md)。

### IDEA 自动加载验证（2026-10-27）

使用现有应用依赖和修改后的配置启动非 Web Spring Boot 上下文，直接断言 `AliyunTranslationProperties` 中的凭据与本机文件一致，不输出凭据。六项检查通过：三个支持的工作目录、环境变量覆盖文件、无文件时使用环境变量、无凭据时保留启动校验。未操作 IDEA 界面、未运行完整业务回归、未调用阿里云；临时验证源码已删除。
