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


## 2026-11-16：MyBatis-Plus 迁移验证

使用 JDK 21、Maven 3.9.9 和独立临时 `mysql:8.0` 容器（仅绑定本地 13318），从空的 `es_notes_lab` 测试库启动。测试上下文排除 ES 客户端、工具类、索引初始化和调度组件，没有读写现有 `mysql8` / `es8` 容器的数据。

执行命令：`mvn -o -Dtest=PersistenceMigrationTest test`。

最终结果：**Tests run: 7, Failures: 0, Errors: 0, Skipped: 0，BUILD SUCCESS**。

覆盖内容：

1. 空库建表、演示初始化及重复启动不重置数据；真实表单登录、角色隔离、CSRF、ID 字符串和未知字段拒绝。
2. 笔记 CRUD、作者权限、JSON 标签往返、日期映射、发布幂等、封面 null/空字符串、敏感内容拒绝后保留旧值、逻辑删除。
3. 我的笔记与公开列表的分页/总数/顺序、越界空页；同步数据库分页包含全部状态，映射昵称与标签，多页无重复且按时间和 ID 排序。
4. 根评论和扁平回复、评论分页及总数、跨笔记回复拒绝、敏感词检测、删除占位与幂等计数。
5. 模拟任务写入失败，验证发布状态回滚，以及评论、计数与任务一起回滚；任务管理 Map 字段名和 null 键保持原约定。
6. 词库 CRUD、禁用 false 值、白名单、重载、不存在规则处理；唯一约束失败后数据库规则及内存快照保持一致。
7. 两个并发请求删除同一评论，只减少一次评论计数。

首轮仅因断言预期笔记 JSON 包含 `authorName` 失败；当前 DTO 的 `@Transient` 会隐藏该属性。保留用户代码，修正断言后重新从空库执行，7 项全部通过。

按会话约定，验证后删除新增临时测试源码和资源，并停止移除测试容器。清理后再次执行 `mvn -o -DskipTests clean package` 验证交付源码能够打包。

本次未执行真实 ES 请求；同步任务只迁移数据库访问，现有 ES 文档转换和 Bulk 实现不在本次验证范围内。数据库架构及已有学习数据无需迁移。


## 2026-11-16：Spring Data 与原生搜索共存

环境：JDK 21、Maven 3.9.9、Spring Boot 3.5.9、Spring Data Elasticsearch 5.5.7、官方客户端 8.19.9、本地 ES 8.19.25。

命令：`mvn -o -Dtest=SearchCoexistenceTest test`。

最终结果：**Tests run: 8, Failures: 0, Errors: 0, Skipped: 0，BUILD SUCCESS**。

1. 两套搜索实现同时存在，Spring Data 模板复用唯一的现有 `ElasticsearchClient`；默认原生实现。
2. 对现有索引只读检索，验证空字符串及 null 关键词行为、字段与日期映射；1002 篇文档中公开查询只统计 902 篇已发布笔记，排除 100 篇草稿。
3. 验证关键词、作者字段、原文/高亮分离，两套搜索命中内容、高亮、总数和顺序一致。
4. 验证多页无重复、末页 size 保持请求值、无命中返回空数组和 `eq`。
5. 原 HTTP 搜索地址和响应结构可用，页码 0 和 size 101 由框架拒绝。
6. 验证 `native` / `spring-data` 配置选择正确；未知配置启动时失败。
7. 验证 Spring Data 将模拟的 3000000000 总数保留为 long，`gte` 映射正确，查询包含发布过滤、排序、分页与高亮。
8. 验证原生实现同样保留 long 总数和 `gte`，并检查高亮 HTML 编码与分页构造。

首轮发现直接 JSON 序列化 Spring Data `SearchHits` 容器中的聚合包装类型会失败，改为记录完整搜索响应 DTO 后通过。配置测试补齐原生服务资源注入所需的模拟客户端后，也验证通过。

测试只导入搜索组件和现有客户端配置，不导入数据源、初始化索引或同步调度，不执行任何 ES 写入。本次没有清空、重建或更改本地 MySQL/ES 数据。新增临时测试验证后删除，清理后再运行 `mvn -o -DskipTests clean package` 检查交付源码。

未重新验证笔记/评论/词库业务、索引写入/删除及同步调度，未实现深分页。本次只验证搜索及新依赖的客户端复用。


## 2026-11-17：进阶功能外围验证

环境：JDK 21.0.7、Maven 3.9.9、Spring Boot 3.5.9、临时 H2 2.4.240（MySQL 兼容模式）。本机 Docker daemon 不可用，本次未运行真实 MySQL 8 集成验证。测试显式排除真实 ES 客户端自动配置、索引初始化和调度，使用 Mockito 替身/真实 TODO；没有连接或写入现有 MySQL/ES。

执行临时 `FeaturesFlowTest`，最终结果 **Tests run: 11, Failures: 0, Errors: 0, Skipped: 0**。写回前合并用户同期修改的 Hutool 依赖、Spring Data 写入/删除与 NoteDocument 注解后，再次执行同组测试通过。

| 验证组 | 覆盖内容 |
| --- | --- |
| HTTP 与参数 | 空建议、TODO 501、草稿/公开可见性、空评论关键词、页码/页大小、非法排序、null 标签、逆序日期、管理员角色边界 |
| 搜索事件 | 原搜索成功返回；非空关键词事件使用服务端 UUID、UTC、实际 total；事件 TODO 失败不影响响应；空关键词/建议不计数 |
| 两套搜索 | 配置切换和非法配置；原生新条件走 TODO；Spring Data 不忽略新筛选 |
| 同步任务 | 发布/评论/删除入队，TODO 失败保留原因，attempts 递增，失败重试，模拟真实确认后才 SUCCESS 并清理错误；投影取最新正文与删除状态 |
| 评论定位 | 真实 Mapper SQL 跨页定位根楼层/回复；删除楼层占位；已删评论与跨笔记定位拒绝 |
| 维护失败 | 阶段持久化、重建服务重建实例仍停写；内容写入/消费 503、读取可用；ES TODO 失败不推进；解除停写 |
| 维护成功 | 模拟 ES 确认后按创建/回填/核对/切换顺序推进；核对 false 保留阶段；回填使用真实数据库投影和计数 |
| 维护并发 | 已进入的写请求持锁期间，prepare 等待；写请求结束后进入维护 |
| 热搜/统计 | 公开热词通过当前敏感词规则；时间窗口校验；管理员统计 TODO 501 |
| 游标成功 | 上下文绑定、令牌轮换、旧令牌不可重放、首批才记录事件、最新 PIT ID、末页自动关闭、主动释放 |
| 游标失败 | PIT 打开后查询失败，尝试关闭，不记录失败搜索事件 |

测试命令（Mockito 以启动 agent 运行，避免沙箱下自附加失败）：

```bash
mvn -o -Dtest=FeaturesFlowTest \
  -DargLine=-javaagent:/Users/hyy/.m2/repository/org/mockito/mockito-core/5.17.0/mockito-core-5.17.0.jar test
```

初次运行遇到 Mockito 自附加受限和测试替身缺少客户端注入，修正临时测试配置后运行；一条维护用例最初将核对失败后的重试次数预期为 1，修正为 2 后通过。没有为通过测试放松业务约束。

网页使用一次性 Node `vm` + 模拟 DOM/API 自检，验证页面 ID、筛选参数/标签/时间、分布渲染、热门请求、输入建议、热搜、连续浏览追加/末页、相关推荐未实现时详情可用、评论高亮、任务失败原因/重试入口、统计比例及 HTML 转义。`node --input-type=module --check` 也通过。该自检不等于真实浏览器或真实后端端到端验证，本次未做页面视觉验收。

按约定删除新增临时 Java 测试、临时 H2 依赖和页面自检文件；保留原有测试（本项目此前无测试源码）。清理后执行离线 `mvn -DskipTests clean package` 验证交付代码。

未验证新 ES DSL、真实 Bulk/PIT/聚合/别名操作、实际索引迁移、多实例同步、压力或两万条以上深分页。新增数据库维护表的真实 MySQL 建表需在下一次启动时验证；没有删除或重建既有业务数据或索引。
