# 分步实施与分工

## 2026-11-17：进阶功能外围实现

ES-04～ES-12 的页面、接口、参数/权限检查、数据库评论定位、搜索事件编排、同步状态/重试、游标上下文和维护窗口已接好。新增 ES 操作集中在 `search/EsPracticeService.java` 留 TODO；原生/模板的旧搜索保留，Spring Data 新条件明确拒绝而非忽略。

新增维护状态表由启动脚本自动建表初始化，原业务表和本地数据保留；本次未连接真实 MySQL/ES。新旧自动同步默认关闭，旧同步练习保留为独立开关。修正原 Spring Data 搜索页码从 1 到 0 的转换；写回前合并了你最新的 Spring Data 写入/删除、Hutool 依赖及文档注解，保留你的实现。

用法和分工见 `ES_FEATURE_TODOS.md`，11 组临时后端测试与页面模拟自检见 `VERIFICATION.md`。下方记录保留为历史，下一步以进阶 TODO 为准。

## 2026-11-16：两套搜索实现共存

新增 Spring Data Elasticsearch 搜索，与原生 Java 客户端实现共用 `NoteSearch` 契约。通过 `app.search.implementation` / `SEARCH_IMPLEMENTATION` 配置选择默认实现，原 `/api/search/notes` 请求和响应保持兼容。

两套实现均支持公开状态过滤、关键词、分页、排序、高亮和 totalRelation。原生实现同步修正状态过滤、高亮标签、总数精度和页大小。复用现有客户端与索引，未更改同步调度及写入/删除练习。用法见 `SPRING_DATA_SEARCH.md`；8 项验证结果见 `VERIFICATION.md`。

## 2026-11-16：MyBatis-Plus 迁移

数据库访问已由 JDBC 迁移到 MyBatis-Plus，包括笔记、评论、登录、词库、同步任务和演示初始化。你新增的同步定时任务也改为使用 Mapper 查询及分页；ES 客户端、索引和 Bulk 逻辑保持现状，继续由你实现。

没有修改表结构，也没有重建或清空现有数据。详细用法见 `MYBATIS_PLUS.md`；本次独立 MySQL 8 验证结果见 `VERIFICATION.md` 的迁移章节。

## 第一步：初始交付

后端业务、MySQL 持久化、Session 权限、发布检查、评论、词库管理、事务任务和简单页面由 Codex 实现。实际验证结果见 `VERIFICATION.md`。

ES 代码保留给你实现。当前 TODO 都是明确的未实现异常，不会返回伪造命中或伪造同步成功。

新项目名 `es-notes-lab`，独立 Spring Boot parent。旧 `es-project` 和旧规划文件不做修改；聚合 POM 仅登记新模块。

## 下一步：你先完成 ES-01

按 `ES_LESSONS.md` 确认 ES 环境、接入官方客户端、设计并创建笔记索引及别名。先不用动业务 CRUD 或写同步 worker。

## 后续步骤

| 顺序 | Codex 负责 | 你负责 |
| --- | --- | --- |
| ES-01 | 说明数据契约、提供业务样例、协助检查 | 客户端配置、连接、mapping、索引和别名 |
| ES-02 | 完善任务消费的业务调度、状态和重试框架 | ES 文档写入/删除，确认真实响应与幂等语义 |
| ES-03 | 保持网页和接口对接，补齐非 ES 的投影/可见性处理 | 全文查询、状态过滤、排序、高亮和响应映射 |
| 第二步业务 | 点赞收藏关系与事务计数、筛选和统计页面 | bool/filter、聚合、热度相关度排序 |
| 搜索质量 | 练习数据和页面交互 | 标题建议、同义词、explain/profile |
| 规模维护 | 维护命令外围、练习数据 | Bulk、PIT/search_after、重建与别名切换 |

每次完成一个可验证步骤后再推进，不一次性铺完所有 ES 练习答案。暂不实现关注、私信、历史回查或自动下架。
