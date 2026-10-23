# 第二阶段验证记录

验证日期：2026-10-23。环境：JDK 21.0.7、Maven 3.9.9、Spring Boot 3.5.9。

## 实际结果

- `i18n-common`、`i18n-starter`、`i18n-response-starter`、`business-server` 四个模块执行 `package` 成功。
- **26 项 HTTP 验收全部通过**：第一阶段 17 项回归，第二阶段 9 项响应翻译检查。包含三种语言、共享引用和重复标签、非翻译字段保持原值、未启用接口直接放行、缺失译文局部回退、后续中文请求不受英文请求影响。
- **16 项临时组件断言通过**：去重及语言/场景参数（两次调用分别断言）、嵌套集合/数组/Map、继承字段、JsonProperty 重命名、JsonIgnore 排除、空值、原对象不变、Advice 注解与转换器选择、JsonView 和 MappingJacksonValue 放行、简体中文与空响应放行、CommonResult 外层结构、无待译字段不调用引擎、空白译文回退、引擎异常回退。组件测试中主动抛出的引擎异常日志为预期结果。
- 25 个 Java 源文件的 56 个显式方法/构造方法通过文档注释及参数/返回值说明检查，30 处 if 的分支大括号检查通过。

HTTP 日志确认：英文和繁体商品请求均为 `slots=8 unique=3 translated=8`；词典缺失商品名的请求为 `slots=4 unique=3 translated=3`。

临时组件测试与源码规范检查文件验证后已删除，不在项目保留新增单元测试文件。长期保留的是 `scripts/verify.py` 集成自检脚本。HTTP 验证启动的进程已停止。

详细条目见 [verification-stage2-results.json](verification-stage2-results.json)。第一阶段记录继续保留，不将历史完整实现的验证结果混入本阶段。

## 构建方式

已有 Maven 缓存带有其他仓库来源标记，默认离线模式无法直接使用。本次在 `/private/tmp/study-i18n-stage2/m2` 建立隔离仓库，链接已有依赖并离线构建，未修改全局 Maven 配置，也未新增外部依赖。

```bash
JAVA_HOME=/Users/hyy/app/sdkman/candidates/java/21.0.7-oracle \
  /Users/hyy/app/apache-maven-3.9.9/bin/mvn -o \
  -Dmaven.repo.local=/private/tmp/study-i18n-stage2/m2 \
  -f /Users/hyy/personal/code/study_group/study-i18n/pom.xml package

cd /Users/hyy/personal/code/study_group/study-i18n
JAVA_HOME=/Users/hyy/app/sdkman/candidates/java/21.0.7-oracle python3 scripts/verify.py
```

临时 Maven 仓库可能被系统清理，长期使用可在正常可访问仓库的环境执行 README 中的标准构建命令。

## 验证边界

仅验证当前示例的注解字段翻译，不涉及翻译中心、缓存、数据库、Feign、网关或真实供应商；没有构建 study_group 的其他示例，也未做大型响应性能测试。固定词典没有收录的文本保留原文，暂不支持任意文本机器翻译。复杂自定义 Jackson 映射不在当前验收范围内。
