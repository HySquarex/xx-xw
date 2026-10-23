# 第四阶段第一步验收记录

日期：2026-10-23。环境：JDK 21.0.7、Maven 3.9.9、Spring Boot 3.5.9，Spring Cloud OpenFeign 4.3.1。

## 实际结果

- 六模块执行 Maven clean package 全部成功。共享 API 为普通 JAR。
- **31 项普通 Feign 检查通过**：启动两个真实服务，使用人工维护的中心译文，显式关闭阿里云，API 调用次数为 0。
- **32 项 live Feign 检查通过**：额外验证业务入口 → Feign → 翻译中心 → 阿里云，以及中心中可查询到机器译文；本次阿里云实际调用 1 次，没有重试。
- **32 项原业务回归通过**：商品注解字段、CommonResult 字符串、裸 String 仍使用原有演示引擎，中心未启动时也可运行。
- **47 项中心回归通过**：DTO 与校验资源迁移后，原接口 JSON 契约、三语言校验、内存存储及部分结果行为正常。
- 检查最终 JAR：业务端包含 Feign 和 translation-api；中心包含 translation-api，不含 Feign 运行时，验证了 optional 依赖及条件配置的边界。

三种语言均验证了跨服务结果。语言透传检查分别读取 Feign 发出的 Accept-Language 与中心响应的 X-Language，确认中心实际解析到同一语言；覆盖自定义头优先、Accept-Language 回退、非法头回退和无头默认值。翻译 target 独立于头语言。

共享校验资源在业务端同样生效；非法请求不触发远程调用。停止中心后，业务演示入口返回三种语言对应的 502；原裸 String 接口仍可用。

真实样例：`欢迎学习远程翻译` → `Welcome to Learning Distance Translation`。这是供应商实际返回，后续返回措辞可能不同。

详细结果见 [verification-feign-results.json](verification-feign-results.json)。日志和原始报告位于 `.run/verification-feign-*.log`、`.run/last-feign-*-verification.json`；所有测试启动的进程均已停止。

## 复验命令

```bash
cd /Users/hyy/personal/code/study_group/study-i18n
mvn clean package
python3 scripts/verify.py
python3 scripts/verify_translation.py
python3 scripts/verify_feign.py

# 可选真实计费 API，需先加载本机配置：
set -a
source .run/aliyun.env
set +a
python3 scripts/verify_feign.py --live
```

本次离线复用了 `/private/tmp/study-i18n-stage2/m2` 已缓存的依赖，未修改全局 Maven 配置。API 与 Feign 版本沿用现有父项目 BOM。没有新增单元测试文件，保留可复验的 HTTP 集成自检脚本。

## 范围

本次未实现 RemoteTranslationEngine、数据库持久化、注册中心或网关；没有压力测试及人为注入读取超时。中心离线的连接失败分支已实际验证，有限读取超时配置已加入。

当前为本机学习项目，批量原文的中心耗时可能超过 Feign 读取超时，中心内存重启会丢失，后续请求可能再次调用收费 API。
