# 裸 String 翻译增量验证

日期：2026-10-23。JDK 21.0.7、Maven 3.9.9。继续扩展第二阶段 DATA_TEXT 模式，支持 Controller 直接返回 String。

- 四个子模块执行 `package` 成功；使用 `/private/tmp/study-i18n-stage2/m2` 离线依赖，未新增依赖或修改全局 Maven 设置。
- **19 项临时组件断言通过**：DATA_TEXT 支持字符串及 Jackson 转换器，默认字段模式不启用字符串转换器，无注解、JsonView、二进制转换器放行；译文保持 String 类型；实际 StringHttpMessageConverter 写出不增加引号，实际 Jackson 转换器保留 JSON 字符串引号和转义；语言与场景参数、空值、空白原文、缺失/空白译文、简体中文跳过、引擎异常回退、CommonResult 模式兼容。
- **32 项 HTTP 检查通过**：原有 29 项全部回归，增加 zh_CN、en_US、zh_TW 裸字符串接口验收，检查正文内容以及 text/plain、UTF-8 响应头。
- 验证进程已停止，临时组件测试文件已删除，未保留新增单元测试文件。集成自检脚本 scripts/verify.py 可继续复用。

示例：`GET /demo/products/text/raw`，请求 `X-Language: en_US` 时，HTTP 正文为 `Helps maintain health`，没有 CommonResult 包裹或 JSON 引号。

详细结果见 [verification-raw-text-results.json](verification-raw-text-results.json)。学习说明见 [第二阶段说明](02-response.md)。

仅扩展 DATA_TEXT 的裸字符串场景，没有更换 HTTP 转换器、改造集合对应关系或接入远程翻译。字符串整体作为一条原文，不解析其中的 JSON/HTML 结构；演示词典未收录时保留原文。未做性能测试。
