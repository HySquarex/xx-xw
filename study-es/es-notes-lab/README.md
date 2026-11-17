# 拾记 · ES Notes Lab

这是旧 `es-project` 旁边的新项目。旧代码保持原样，新项目使用独立数据库 `es_notes_lab`，默认 HTTP 端口 `9202`。

项目提供笔记业务，以及原生 Java 客户端与 Spring Data Elasticsearch 两套搜索实现。索引初始化、写入与同步练习继续保留在现有代码中，由你逐步完善。

## 当前已完成

- 同源 Session 登录、退出、CSRF 防护、普通用户与管理员权限。
- 笔记草稿、发布、编辑、逻辑删除、公开最新列表、我的笔记。
- 评论与回复、两层楼层展示、逻辑删除占位和事务计数。
- `houbb/sensitive-word` 自定义阻断词和白名单，新增、编辑、删除、启停、重载和试检测。
- 发布和已发布笔记修改时检查标题、正文、分类、标签；评论检查正文。命中时返回原文位置，不静默修改内容。
- 内容变更与 `search_sync_task` 在同一事务保存；管理员可查看真实待处理任务。
- 简单响应式网页，包括发现、我的笔记、编辑、详情评论、词库管理。

## 留给你的 ES 练习

学习路线见 [ES 第一课](docs/ES_LESSONS.md)。搜索已提供两套可对照的实现；`NoteSearchService` 中的索引初始化、写入和删除仍是你的练习入口。

搜索接口 `POST /api/search/notes` 默认使用原生实现；设置 `SEARCH_IMPLEMENTATION=spring-data` 并重启即可切换到 Spring Data，详见 [两套搜索实现](docs/SPRING_DATA_SEARCH.md)。两套实现只检索已发布笔记，并支持分页与安全高亮。同步任务已有单实例串行消费、失败记录和重试，实际 ES 操作由你实现；首页“最新笔记”继续使用数据库时间列表。

## 启动

要求 JDK 21、Maven 3.9、Docker Compose。项目有独立 Spring Boot parent，既可单独打开，也可在 `study-es` 聚合工程中导入。

```bash
cd /Users/hyy/personal/code/study_group/study-es/es-notes-lab
cp .env.example .env
```

编辑 `.env`，设置本地数据库密码和 `DEMO_PASSWORD`（至少 8 个字符）。然后：

```bash
docker-compose --env-file .env up -d mysql
bash scripts/run.sh
```

本机提供的是独立 `docker-compose` 命令；如果你的环境安装了 Compose 插件，可使用等价的 `docker compose`。MySQL 首次初始化可能需要等待；可运行 `docker-compose ps` 查看容器健康状态，健康后再启动应用。

打开 [http://localhost:9202](http://localhost:9202)。账号 `alice`、`bob`、`admin` 共用你首次启动时设置的 `DEMO_PASSWORD`。`admin` 可管理词库，普通用户只能修改自己的内容。修改环境变量不会重置已有账号密码。

`.env` 由启动脚本导出给 Spring Boot；直接运行 IDE/Maven 时也需要显式配置对应环境变量，Spring Boot 不会自动读取 `.env`。

数据库表结构位于 `src/main/resources/db/schema.sql`，创建缺失的表，并为新维护状态表插入缺失的单例行，不覆盖旧数据。第一次在空数据库启动时创建演示账号、两篇笔记和阻断词“测试禁用词”；之后启动不重置数据，空词库也能保持为空。

停止数据库可用 `docker-compose stop mysql`，不要使用带 `-v` 的删除命令来重启环境，以免删除自己的学习数据。

## 技术与范围

Java 21、Spring Boot 3.5.9、MySQL 8.0、MyBatis-Plus 3.5.15、Spring Security、sensitive-word 0.29.5、原生 HTML/CSS/JavaScript。数据库增删改查使用 `BaseMapper` 和 Wrapper，联表及行锁查询使用 Mapper XML，分页由 MyBatis-Plus 插件处理。迁移说明见 [MyBatis-Plus 数据访问](docs/MYBATIS_PLUS.md)；项目不依赖旧工程的共用 starter。

项目已接入官方客户端与 Spring Data Elasticsearch 5.5.7，Spring Data 模板复用现有客户端。启动需要 MySQL 和 ES；连接、索引初始化与定时同步沿用现有配置。本次搜索接入没有重建索引或迁移已有数据。

筛选分布、热门、推荐、建议、评论搜索、热搜统计、连续浏览和索引重建的页面/业务流程已接好，新增 ES 操作全部留 TODO。入口与验收见 [进阶 TODO](docs/ES_FEATURE_TODOS.md)。同步调度默认关闭，手动验收后再启用；原定时同步练习保留为显式开关。点赞收藏、历史敏感词回查、下架整改、私信和关注暂不实现。

- [进阶功能的 TODO 与验收](docs/ES_FEATURE_TODOS.md)
- [两套搜索实现与配置切换](docs/SPRING_DATA_SEARCH.md)
- [接口说明](docs/API.md)
- [ES 第一课与后续路线](docs/ES_LESSONS.md)
- [当前进度和分工](docs/PROGRESS.md)
- [实际验证记录](docs/VERIFICATION.md)

新增临时单元/集成测试按会话约定在验证后删除；验证命令和结果保留在文档。早期业务流程使用真实 MySQL 8.0 验证；本次进阶流程使用临时 H2 MySQL 兼容模式与模拟 ES 验证，未连接真实 MySQL/ES。项目不提供备用业务数据库。
