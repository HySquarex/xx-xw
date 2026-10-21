# 第一阶段验证记录

验证日期：2026-10-21。环境：JDK 21.0.7、Maven 3.9.9、Spring Boot 3.5.9。

## 回撤范围

只保留 `i18n-common`、`i18n-starter`、`business-server` 三个模块，以及第一阶段的文档和脚本。

已移除响应翻译、翻译中心、Feign API / 客户端、网关、数据库脚本及对应的后续示例。保留模块的旧构建产物已清理并重新生成。

回撤前检查确认示例源码与上次交付一致；完整项目（含原构建产物、验证记录）及父 POM 已备份，并按文件校验内容一致：

`/Users/hyy/personal/code/study_group-backups/study-i18n-full-20261021-133052.tar.gz`

原完整实现的 177 项临时测试和 33 项联调记录随备份保存，不作为当前阶段的验证结论。

## 本次实际验证（三种语言）

- 3 个子模块执行 `clean package` 成功；源码与生成的 JAR 均只含三种语言资源。
- 单业务进程的 **17 项 HTTP 验收全部通过**：`en_US`、`zh_CN`、`zh_TW` 静态文案，语言头优先级与回退、已移除语种回退，三种语言的业务异常和参数校验，以及有效表单原样返回。
- 检查业务 JAR，不含 Feign、响应翻译、中心客户端、网关或已撤回的商品响应类。
- 12 个 Java 源文件的 38 个方法文档注释和 12 处条件分支大括号检查通过。
- 启动脚本与 Python 自检语法、文档链接、Git 已跟踪改动的空白检查通过。

本次没有新增单元测试文件；集成自检脚本可重复运行。验证进程已停止，报告见 [verification-results.json](verification-results.json)。

## 构建与验证边界

本次构建复用上次准备的临时 Maven 仓库，以离线模式执行，未修改全局 Maven 设置：

```bash
JAVA_HOME=/Users/hyy/app/sdkman/candidates/java/21.0.7-oracle \
  /Users/hyy/app/apache-maven-3.9.9/bin/mvn -o \
  -Dmaven.repo.local=/private/tmp/study-i18n-work/m2 \
  -f /Users/hyy/personal/code/study_group/study-i18n/pom.xml clean package
```

未构建 study_group 的其他示例。后续阶段已撤回，本次未运行 Feign、数据库、网关或真实翻译供应商验证。

本阶段及后续阶段只支持 `en_US`、`zh_CN`、`zh_TW`。当前仅支持 properties 静态文案，第一阶段确认后再进入第二阶段。
