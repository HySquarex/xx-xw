# 原生与 Spring Data 搜索共存

Spring Boot 3.5.9 管理 `spring-boot-starter-data-elasticsearch`，本次解析版本为 Spring Data Elasticsearch 5.5.7。保留现有 `elasticsearch-java:8.19.9`；与本地 ES 8.19.25 已完成只读联调。

## 切换实现

`application.yml`：

```yaml
app:
  search:
    implementation: ${SEARCH_IMPLEMENTATION:native}
```

- `native`：原生 Java 客户端，默认行为。
- `spring-data`：Spring Data `ElasticsearchOperations` + `NativeQuery`。

通过 IDE 环境变量或项目 `.env` 设置 `SEARCH_IMPLEMENTATION=spring-data`，重新启动应用即可切换。`.env` 由 `scripts/run.sh` 导出，IDE 不会自动加载它。也可以直接将配置项写为 `implementation: spring-data`。未知配置值在启动时明确报错。

两套 Bean 同时存在，`SearchController` 根据配置选择一个，不需要改变网页、接口地址或请求体：

```http
POST /api/search/notes
Content-Type: application/json

{"keyword":"杭州","page":1,"size":12}
```

## 代码入口

| 文件 | 作用 |
| --- | --- |
| `search/NoteSearch.java` | 共用搜索契约和请求/响应 DTO |
| `search/NoteSearchService.java` | 保留原生查询；索引初始化、写入和删除的练习方法仍在原位置 |
| `search/SpringDataNoteSearchService.java` | 新增 Spring Data 搜索实现 |
| `search/SearchController.java` | 根据配置选择实现，保留原 HTTP 契约 |
| `pojo/es/NoteDocument.java` | 同时声明 Jackson 和 Spring Data 读取映射 |

Spring Data 自动配置的 `ElasticsearchTemplate` 使用现有 `ElasticsearchClient`，继续使用原来的 HTTPS、凭据和传输配置。本次没有创建 Repository 或额外配置一套客户端，也没有通过 Spring Data 建表、写入文档或调整索引 mapping。

## 一致的查询行为

两套实现都执行 `multi_match` 关键词检索和 `PUBLISHED` 状态过滤。空关键词查询全部已发布文档。按相关度降序和 `note_id` 降序排序，使用相同页码和页大小，以及 `<mark>` 高亮和 HTML 编码。

同时对齐原生搜索的既有问题：补充发布状态过滤、使用实际存储的 `authorName` 字段、将 `<em>` 改为前端支持的 `<mark>`、总数不再转成 int、末页 `size` 保持请求值，未命中的高亮字段返回空数组。`summary` 使用未加高亮的原始正文。

两套实现均保留 `totalRelation` 的 `eq`/`gte` 含义，不强制统计全部命中。普通分页仍受 ES 默认 10000 结果窗口限制；本次不实现 PIT/search_after。

## 兼容现有文档

现有 `_source` 使用 `note_id`、`author_id`，其他字段为驼峰，例如 `authorName` 和 `publishedAt`。新代码按现有文档读取，不重建索引、不迁移数据，也不全局更改命名策略。

Jackson 的 `@JsonProperty` 与 Spring Data 的 `@Field` 是两套独立映射，因此 ID 字段都显式声明。Spring Data 的日期转换使用 `uuuu-MM-dd HH:mm:ss`，与已有源文档的秒级字符串兼容；它不依赖 ES 客户端的 Jackson 时间模块。

`@Document(createIndex = false)` 声明读取目标；没有为当前已有的驼峰时间字段提交新的 mapping。未来统一驼峰/下划线命名时，需要同时调整写入、查询和索引结构。

## 验证

8 项临时验证通过，具体记录见 `VERIFICATION.md` 的 Spring Data 搜索章节。只读检查时索引有 1002 篇文档，其中 902 篇发布、100 篇草稿；两套公开查询都返回 902 条总数。测试未启动数据库、索引初始化和同步定时任务，未修改任何现有文档。

## 进阶筛选的边界

2026-11-17 扩展了共用 SearchInput：分类、标签、UTC 发布时间范围、排序及聚合标志。原生实现将新条件交给 `EsPracticeService.search` 的 TODO；Spring Data 的对应分支暂时返回明确 501，等待你用 NativeQuery 补齐。不带新条件的原搜索仍按配置执行。完整分工见 `ES_FEATURE_TODOS.md`。
