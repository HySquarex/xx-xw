# 第四阶段第二步验收记录

日期：2026-10-23。环境：JDK 21.0.7、Maven 3.9.9、Spring Boot 3.5.9。

## 实际执行结果

- 七模块 clean package 成功，新增 translation-client 普通 JAR；业务不再包含 DemoTranslationEngine。
- **42 项普通自动响应检查通过**：前 32 项覆盖原静态文案、语言、异常、校验、商品字段、包装字符串和裸字符串；新增中心更新立即生效、唯一文本批量去重、简体/无注解不调用中心以及中心离线时三种响应保留原文。启动两个真实服务，中心人工录入数据，供应商关闭。
- **31 项直接 Feign 回归通过**：三语言传递、中心响应、共享校验、目标语言独立性、显式翻译入口离线 502 等。该入口继续和自动响应翻译使用不同错误策略。
- **16 项真实自动响应检查通过**：实际经过业务 Controller → Advice → RemoteTranslationEngine → Feign → 中心 → 阿里云，完成英文商品字段、CommonResult 字符串、裸字符串及繁体文本回填。实际 API 调用 4 次，无重试；同文本后续命中中心内存不再请求阿里云。
- **20 项临时故障注入检查通过**：HTTP 500、业务失败码、null 响应、空 data、空 translations、缺失/空白译文、JSON 解码失败、真实读取超时均保留原文且未叠加 Feign 重试；部分映射只更新对应字段，Locale→协议语言码与 scene 转换正确。

临时故障检查使用本机 HTTP 端点向真实 Feign 客户端返回受控故障，并用 150ms 测试读取超时触发降级。这仅是测试夹具，不是生产翻译实现；临时测试源码执行后已删除。保留实际结果和可重复运行的业务集成自检脚本。

真实 API 返回样例：

| 原文 | en_US | zh_TW |
|---|---|---|
| 健康茶 | Health Tea | 本次未调用该项 |
| 帮助保持健康 | help keep healthy | 幫助保持健康 |
| 精选商品 | Featured Products | 本次未调用该项 |

对比基于中心实际返回，未硬编码要求机器必须输出某一措辞。编码、金额、外层 success 消息和纯文本 Content-Type 同时验证。

详情见 [verification-remote-results.json](verification-remote-results.json)。报告与日志位于 `.run/last-response-*-verification.json`、`.run/verification-response-*.log`、`.run/verification-remote-failures.log`。本次所有测试进程已停止。

## 复验

```bash
cd /Users/hyy/personal/code/study_group/study-i18n
mvn clean package
python3 scripts/verify.py
python3 scripts/verify_feign.py

# 可选真实计费 API：
set -a
source .run/aliyun.env
set +a
python3 scripts/verify.py --live
```

使用 JDK 21。本次构建离线复用 `/private/tmp/study-i18n-stage2/m2` 的已有依赖，没有新增第三方库或修改全局 Maven 设置。已有中心 47 项脚本保留；中心生产代码本次未改动，未重复执行该组检查。

## 未覆盖范围

未做压力测试、所有供应商错误码覆盖、自定义 Jackson 重排或持久化恢复测试。客户端当前同步调用，只有 Feign 连接/读取超时，尚无整体分批预算与并发隔离。中心数据重启丢失，冷缓存并发也可能重复调用阿里云。

架构与调用流程见 [整体总结](architecture.md)。参考项目版本问题和解决方式见 [版本对比](version-comparison.md)，其中参考项目的线程饥饿风险是源码推断，未做生产故障复现。
