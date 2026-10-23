# 第三阶段第一步验收记录

日期：2026-10-23。环境：JDK 21.0.7、Maven 3.9.9、Spring Boot 3.5.9。

## 实际结果

- 五个模块 `i18n-common`、`i18n-starter`、`i18n-response-starter`、`business-server`、`translation-server` 执行 `package` 全部成功。
- **38 项中心 HTTP 检查通过**：首次查询为空，三种语言录入和查询，重复原文去重，缺失译文省略，同键更新，更新不覆盖其他目标语言，重复保存，场景及源语言隔离，原文空格和特殊字符保留，请求头语言不覆盖正文目标语言，写入/查询输入边界，非法更新不污染原值，三种语言校验文案，重启后内存数据清空。
- **32 项原业务服务 HTTP 回归通过**：第一阶段静态文案、异常和校验；第二阶段注解字段、CommonResult 字符串以及裸 String 翻译。业务服务依旧使用本地演示引擎。
- 新增 7 个 Java 源文件的 9 个显式方法/构造方法通过多行文档注释、参数和返回值说明检查；1 处 if 分支使用完整大括号。
- 所有验收进程已停止。没有新增单元测试文件，临时源码规范检查工具已删除；保留可重复运行的集成自检脚本。

详细记录见 [verification-center-results.json](verification-center-results.json)。中心运行日志位于 `.run/verification-translation-server.log`，最近结果位于 `.run/last-translation-verification.json`。

## 复现命令

本次离线复用已有隔离依赖仓库，未新增外部依赖或修改全局 Maven 设置：

```bash
JAVA_HOME=/Users/hyy/app/sdkman/candidates/java/21.0.7-oracle \
  /Users/hyy/app/apache-maven-3.9.9/bin/mvn -o \
  -Dmaven.repo.local=/private/tmp/study-i18n-stage2/m2 \
  -f /Users/hyy/personal/code/study_group/study-i18n/pom.xml package

cd /Users/hyy/personal/code/study_group/study-i18n
JAVA_HOME=/Users/hyy/app/sdkman/candidates/java/21.0.7-oracle python3 scripts/verify_translation.py
JAVA_HOME=/Users/hyy/app/sdkman/candidates/java/21.0.7-oracle python3 scripts/verify.py
```

临时仓库可能被系统清理；正常仓库可访问时，使用 README 的标准 Maven 构建命令。

## 阶段边界

仅交付本机运行的内存翻译中心。没有增加数据库、缓存、供应商、共享 Feign API、远程引擎、网关或完整管理后台。没有进行并发压力和性能测试，也没有构建 study_group 中其他示例。

内存存储重启丢失；中心维护的译文尚未影响业务服务响应。独立中心的权限体系和对外部署不属于本步骤。
