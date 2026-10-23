# DATA_TEXT 增量验证

日期：2026-10-23。JDK 21.0.7、Maven 3.9.9。仅扩展第二阶段，新增显式的 CommonResult<String> data 翻译模式。

- 四个子模块执行 `package` 成功；复用 `/private/tmp/study-i18n-stage2/m2` 现有依赖，离线构建，未新增依赖或修改全局 Maven 设置。
- 19 项临时组件断言通过：仅修改 data、完整保留外层字段、原对象不变、语言/场景参数、默认字段模式兼容、null/数字/List/Map/DTO 放行、空白文本不调用引擎、缺失译文保留原文、类级模式与方法覆盖、空响应、简体中文跳过、引擎异常回退、转换器范围保持不变。
- 29 项 HTTP 验收通过：原有 26 项全部回归，再新增 zh_CN、en_US、zh_TW 三项 CommonResult 字符串 data 检查。
- HTTP 验证进程已停止；临时组件测试文件执行后删除，没有向项目提交单元测试文件。保留集成自检脚本 `scripts/verify.py`。

详细记录见 [verification-data-text-results.json](verification-data-text-results.json)。

示例接口：`GET /demo/products/text`。请求 `X-Language: en_US` 时，data 为 `Helps maintain health`；原来的 `msg=success` 保持不变。

当前只支持 CommonResult 顶层字符串 data，默认模式仍为 ANNOTATED_FIELDS。裸 String 返回值、自定义序列化结构变换、Feign、翻译中心均未扩展，也未做性能测试。学习文档见 [第二阶段说明](02-response.md)。
