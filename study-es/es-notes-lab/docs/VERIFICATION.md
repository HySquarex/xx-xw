# 第一步实际验证记录

验证日期：2026-11-12。验证使用独立临时 MySQL 容器和独立端口，未连接旧项目数据库，也未连接或修改 Elasticsearch。

## 真实 MySQL 集成验证

环境：JDK 21.0.7、Maven 3.9.9、MySQL 8.0、Spring Boot 3.5.9。

临时 `BusinessFlowTest` 使用 Spring Boot、MockMvc、真实表结构、真实数据库事务和实际登录流程，共 **6 组测试，0 失败、0 错误、0 跳过**，Maven 输出 `BUILD SUCCESS`。

| 验证组 | 实际覆盖 |
| --- | --- |
| 身份与接口边界 | 表单登录、CSRF、角色保护、非法参数、未知 JSON 字段、错误路径和页码、404/405、搜索未实现时 501 |
| 笔记与同步任务 | 草稿可见性、内容归属、发布、重复发布幂等、编辑和逻辑删除、真实 PENDING 任务数量 |
| 事务回滚 | 临时使同步任务写入失败，确认发布返回 500，笔记仍为 DRAFT，未留下任务 |
| 发布敏感词检查 | emoji 后的原文位置、草稿发布失败、已发布编辑失败保留旧内容、标签检查 |
| 评论与计数 | 评论和回复、跨笔记回复拦截、作者权限、根评论删除占位、重复删除不重复扣数 |
| 自定义词库 | 增删改、重复规则回滚、白名单、停用和重载、邮箱/数字不误拦截、全角英文字母及繁体中文归一化、原文位置 |

当时执行的命令形式如下，密码通过本次验证的临时凭据提供：

```bash
mvn -B test \
  -Dspring.datasource.url='jdbc:mysql://127.0.0.1:13317/es_notes_lab?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true' \
  -Dspring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver \
  -Dspring.datasource.username=notes \
  -Dspring.datasource.password="$MYSQL_PASSWORD"
```

早期还使用 H2 完成了 5 组兼容性验证；最终依据以上真实 MySQL 的 6 组结果交付。任务写入失败和重复规则测试中出现的异常日志为有意触发，测试均成功。

按照当前仓库的测试偏好，新增临时测试文件和 H2 依赖在验证后删除，不保留到交付代码。因此交付后的 `mvn test` 不会重跑上述临时用例，本文保留当时的覆盖范围和结果。

## 网页验证

已通过实际页面操作验证：

- Alice 登录、编辑新笔记并发布，公开最新列表出现该笔记。
- 打开笔记详情、发布评论，评论在详情中显示。
- 退出、切换为管理员、进入内容管理。
- 新增阻断词“网页测试词”，页面显示词库已生效；在线检测命中原文范围 `3–8`。
- 桌面视口及窄窗口下的主要页面；验证结束时浏览器无捕获到的 JavaScript error。

预览截图使用临时测试数据，不作为初始演示数据导入：

![笔记首页](images/home.jpg)

![词库管理与命中](images/word-management.jpg)

## 构建与静态检查

- 交付源码执行 `mvn -B clean package -DskipTests` 成功。
- `node --check src/main/resources/static/assets/app.js` 通过。
- `bash -n scripts/run.sh` 通过。
- `docker-compose -f compose.yaml config --quiet` 通过；本机未提供 `docker compose` 子命令，启动说明使用实际可用的独立命令。
- 最终文件交付后核对源文件与聚合 POM，并执行差异空白检查。

## 当前边界

ES 索引初始化、文档同步和全文搜索留给学习者实现，未进行 ES 功能验证。搜索接口返回 501，同步任务保持 PENDING；没有伪造成功状态。尚未进行并发压力测试，词库热更新当前仅支持单实例。

网页预览进程和验证用的临时 MySQL 容器在交付前停止并清理；实际使用请按 README 启动独立的持久化学习环境。
