# 第三阶段第二步验收记录

日期：2026-10-23。环境：JDK 21.0.7、Maven 3.9.9、Spring Boot 3.5.9。

## 已实际执行

- 五模块 Maven package 成功，使用与原项目相同的阿里云 SDK 版本。
- **14 项真实 API 检查通过**，共 3 次 TranslateGeneral 请求、没有重试。没有使用模拟供应商。
- **47 项中心 HTTP 检查通过**，包括原 38 项以及新增翻译接口、关闭供应商、相同语言返回原文和输入边界；普通回归显式关闭供应商。
- **32 项原业务 HTTP 检查通过**，覆盖已有静态国际化、响应字段、CommonResult<String> 和裸 String。
- **14 项临时组件检查通过**：SDK 异常与业务错误重试、语言映射和 general 场景、超时及 SDK 自动重试配置、部分成功、空结果、5000 字符边界、禁用供应商、中断恢复、中心去重、并发人工写入优先、内存命中和失败保留已有结果。
- 日志未出现用户提供的 AccessKey ID 或 Secret；凭据文件被 Git 忽略，权限 600。
- 本次启动的服务均已停止。临时组件测试源码和类文件已删除，保留 HTTP 自检脚本。

真实 API 首次查询都无预置结果；翻译后可从内存查询到结果，再次翻译没有新增 API 调用；人工维护的译文也没有调用 API。

| 方向 | 原文 | 实际返回 |
|---|---|---|
| zh_CN → en_US | 欢迎使用翻译服务 | Welcome to Translation Services |
| zh_CN → zh_TW | 软件开发与数据处理 | 軟件開發與數據處理 |
| en_US → zh_CN | Welcome to the translation service | 欢迎来到翻译服务 |

详细结果见 [verification-aliyun-results.json](verification-aliyun-results.json)。服务日志和原始报告保存在 Git 忽略的 `.run/` 中。

## 复验

在 study-i18n 目录，使用 JDK 21 构建后执行：

```bash
mvn package
python3 scripts/verify.py
python3 scripts/verify_translation.py

# 以下会调用真实计费 API；正常三次，失败时可能重试。
set -a
source .run/aliyun.env
set +a
python3 scripts/verify_aliyun.py
```

本次构建离线复用 `/private/tmp/study-i18n-stage2/m2` 中已存在的依赖，未修改全局 Maven 配置。正常环境可使用上面的标准命令；临时依赖目录可能被系统清理。

## 验证边界

真实联调覆盖成功路径和内存命中；SDK 异常、业务错误、空译文和中断等失败分支使用临时 SDK 替身验证，没有人为对真实服务制造故障。SDK 替身仅存在于临时测试中，交付代码只包含真实阿里云适配器。

未进行压力测试或验证所有阿里云错误码；当前无整体批量超时和并发请求合并。译文仍仅在内存，尚未连接业务端 Feign，持久化按约定延后。
