# 拾记 · ES Notes Lab

这是旧 `es-project` 旁边的新项目。旧代码保持原样，新项目使用独立数据库 `es_notes_lab`，默认 HTTP 端口 `9202`。

第一步提供真实可运行的笔记业务；涉及 Elasticsearch 的实现由你完成。当前没有创建、连接或修改任何 ES 索引。

## 当前已完成

- 同源 Session 登录、退出、CSRF 防护、普通用户与管理员权限。
- 笔记草稿、发布、编辑、逻辑删除、公开最新列表、我的笔记。
- 评论与回复、两层楼层展示、逻辑删除占位和事务计数。
- `houbb/sensitive-word` 自定义阻断词和白名单，新增、编辑、删除、启停、重载和试检测。
- 发布和已发布笔记修改时检查标题、正文、分类、标签；评论检查正文。命中时返回原文位置，不静默修改内容。
- 内容变更与 `search_sync_task` 在同一事务保存；管理员可查看真实待处理任务。
- 简单响应式网页，包括发现、我的笔记、编辑、详情评论、词库管理。

## 留给你的 ES 练习

从 [ES 第一课](docs/ES_LESSONS.md) 开始。`NoteSearchService` 中的 `TODO ES-01/02/03` 是明确的实现入口。

目前搜索接口返回 HTTP `501` 和“搜索功能尚未开放”，同步任务停留在 `PENDING`。首页“最新笔记”是数据库时间列表，不是假装完成的全文搜索。页面已按搜索响应契约接好结果、分页和安全高亮渲染。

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

数据库表结构位于 `src/main/resources/db/schema.sql`，只创建缺失的表，不删除旧数据。第一次在空数据库启动时创建演示账号、两篇笔记和阻断词“测试禁用词”；之后启动不重置数据，空词库也能保持为空。

停止数据库可用 `docker-compose stop mysql`，不要使用带 `-v` 的删除命令来重启环境，以免删除自己的学习数据。

## 技术与范围

Java 21、Spring Boot 3.5.9、MySQL 8.0、MyBatis-Plus 3.5.15、Spring Security、sensitive-word 0.29.5、原生 HTML/CSS/JavaScript。数据库增删改查使用 `BaseMapper` 和 Wrapper，联表及行锁查询使用 Mapper XML，分页由 MyBatis-Plus 插件处理。迁移说明见 [MyBatis-Plus 数据访问](docs/MYBATIS_PLUS.md)；项目不依赖旧工程的共用 starter。

第一步没有引入 ES 客户端依赖、ES 配置或定时消费任务，因此启动笔记和词库功能只需 MySQL。ES 与 Kibana 环境、客户端、mapping、查询和同步将在练习中由你逐步接入。

点赞收藏、筛选聚合、搜索建议、深分页、索引重建是后续步骤。历史敏感词回查、下架整改、私信和关注不属于当前范围。

- [接口说明](docs/API.md)
- [ES 第一课与后续路线](docs/ES_LESSONS.md)
- [当前进度和分工](docs/PROGRESS.md)
- [实际验证记录](docs/VERIFICATION.md)

新增临时单元/集成测试按会话约定在验证后删除；验证命令和结果保留在文档。最终业务流程已在真实 MySQL 8.0 上验证，项目不提供备用业务数据库。
