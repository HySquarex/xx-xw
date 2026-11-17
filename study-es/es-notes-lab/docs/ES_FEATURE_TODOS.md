# 进阶功能：实现入口与验收

本次已接好页面、HTTP 契约、权限检查、数据库投影、任务消费/重试、游标管理和索引维护流程。新增 ES 操作全部留给你实现。默认 `native`，原关键词搜索继续可用；新功能遇到未完成的 ES 方法返回 **501**，不使用数据库搜索替代，也不伪造结果或完成状态。

所有你新增的 ES 调用应在调用前后记录请求和真实响应，对象按 JSON 输出。

从 `src/main/java/com/study/esnotes/search/EsPracticeService.java` 开始，按编号替换 TODO 方法体。无需改页面地址，也不用先重写业务 CRUD。

## 先统一字段，再做第一项

`NoteDocument` 的 `note_id` / `author_id` 是下划线，其余主要是驼峰；现有初始化 mapping 则包含 `author_name`、`comment_count`、`published_at` 等名称。日期序列化沿用 `yyyy-MM-dd HH:mm:ss`。先检查真实 mapping 和样本文档，选定命名约定，让文档、mapping、DSL、投影及两种搜索实现一致。

发布时间/更新时间必须实际映射为 `date`，计数为数值，分类、标签、状态为 `keyword`。Java `@Field` 不会修改已存在索引。类型冲突通过新版本索引验证迁移；保留旧索引。当前没有替你迁移本地索引。

## TODO 对照表

| 练习 | 方法 / 文件 | 已接好的业务 | 你补齐的 ES 内容 |
| --- | --- | --- | --- |
| ES-04 | `EsPracticeService.search` | 分类、多个标签、UTC 时间范围、排序、分布控件及参数校验 | bool/filter、range、排序、terms 聚合和结果映射 |
| ES-05 | 同上，`sort=hot` | 发现页热门入口和热度排序选项 | function_score、commentCount 平滑、发布时间衰减 |
| ES-06 | `related` | 详情相关推荐；先验证参照笔记可见性 | 标签重合/MLT，仅公开候选，排除自己 |
| ES-07 | `suggestions` | 输入防抖、去除过期请求结果、点击建议搜索；空输入直接清空 | 标题前缀查询、发布过滤、去重 |
| ES-08 | `comments`、`synchronize` | 评论搜索、高亮展示、楼层/回复定位、评论文档和同步投影 | 独立评论索引，noteId 与删除状态过滤、查询/高亮和增量写入 |
| ES-09 | `recordEvent` / `trending` / `statistics` | 正式搜索事件、热搜入口、当前敏感规则过滤、管理员统计窗口 | 事件索引写入、terms、UTC date_histogram、零结果聚合 |
| ES-10 | `synchronize` | 事务入队、数据库最新状态、真实任务状态、手动消费、失败重试 | 固定 ID upsert/delete、逐项确认 Bulk，失败抛异常 |
| ES-11 | `openPit` / `cursor` / `closePit` | 连续浏览、条件绑定、不透明令牌、轮换、过期、主动释放 | PIT + search_after、稳定排序、续期、真实末页判断 |
| ES-12 | `createVersion` / `backfill` / `verifyVersion` / `switchVersion` | 跨重启保存阶段、内容停写、暂停消费、主键分页回填、顺序约束 | 新版本 mapping、Bulk、实际数量与样例核对、读写别名切换 |

`SpringDataNoteSearchService.search` 也留有 ES-04/05 TODO。当前选择 `spring-data` 时，带新筛选、排序或聚合条件会明确返回 501，避免忽略参数。先完成原生版，再选这个方法对照实现。

## 搜索与结果分布

原请求 `{ "keyword": "杭州", "page": 1, "size": 12 }` 仍可用。扩展请求：

```json
{
  "keyword": "杭州",
  "page": 1,
  "size": 12,
  "category": "户外",
  "tags": ["徒步", "周末"],
  "publishedFrom": "2026-11-01T00:00:00",
  "publishedTo": "2026-11-17T23:59:59",
  "sort": "newest",
  "facets": true
}
```

- `sort`：`relevance`（默认）、`newest`、`comments`、`hot`。空关键词 + hot 为热门笔记。
- 标签必须全部满足；日期按 UTC 解释，两端都包含；缺失条件表示不限制。
- `facets=true` 返回 `SearchPage.facets`，包含 `categories` / `tags`，各项为 `{key,count}`。聚合基于全部匹配文档，随当前所有条件收窄，不能统计当前页代替聚合。未请求时 facets 为 null。
- `items` 原文与高亮分离，高亮必须由 ES 使用 HTML 编码和不带属性的 `<mark>` 标签生成。
- 结果总数仍保留 long 与 `eq`/`gte`。网页会显示“至少”。

先用“杭州 + 户外”，再叠加标签、时间和排序，最后启用分布。验证草稿/删除内容不进入结果或桶。

## 评论搜索与楼层定位

- `GET /api/notes/{id}/comments/search?keyword=装备&page=1&size=10`
- 响应 `CommentPage`：`items,total,totalRelation,page,size`。命中包含 `commentId,rootId,replyToCommentId,authorName,content,highlights,createdAt`，ID 为字符串。
- `GET /api/notes/{id}/comments/{commentId}/location?size=10` 已用 MySQL 实现，返回 `commentId,rootId,rootPage,replyPage`；根评论的 replyPage=0。楼层按 ID 升序，删除根楼层保留占位。
- 搜索前检查笔记当前公开可见；定位时再次检查笔记与评论的最新状态，拒绝跨笔记或已删除评论。

ES 查询仍需限定当前 noteId、deleted=false，并由同步删除旧评论文档。笔记删除后，评论搜索入口会立即因数据库可见性检查被拒绝。

## 搜索事件、热搜和统计

`SearchEvent` 使用服务端 UUID、裁剪空白后的关键词、UTC 时间、实际 total 和 totalRelation。按页搜索的每次成功请求算一次搜索；连续浏览只记首批。建议、空关键词、不成功的搜索不计入。事件写入失败仅记日志，原搜索继续返回。

- `GET /api/search/suggestions?prefix=杭州徒` → 标题字符串数组。
- `GET /api/notes/{id}/related?size=6` → `SearchHit` 数组。
- `GET /api/search/trending` → 最近滚动 24 小时的 `{keyword,searches}` 数组，最多 10 条；返回前过滤当前敏感词。聚合候选要先按次数排好序，过滤后可能不足 10 条。
- `GET /api/admin/search-statistics?from=2026-11-01T00:00:00Z&to=2026-11-08T00:00:00Z` → `Statistics`。默认最近七天，左闭右开、UTC 按日统计，zeroResultRate 为 0～1 的比例，无事件时返回 0。原始无结果词仅管理员可见。

新增事件/评论文档含 Instant；现有 ES ObjectMapper 已注册 JavaTimeModule，但仍需为实际索引显式选择时间格式并验证往返。

## 同步任务如何练习

1. 发布或修改公开笔记、删除笔记、增删评论时，现有业务事务写入 `search_sync_task`，事务失败则一起回滚。
2. `POST /api/admin/search-sync/run?size=20` 串行取 PENDING 任务，读取数据库最新笔记（含 DELETED）及全部评论，再调用 `synchronize(Projection)`。
3. `Projection.published=false` 时删除该笔记及其评论索引文档；公开笔记 upsert，deleted 评论 delete。固定数据库 ID 为 `_id`，不存在的删除按成功处理。
4. `synchronize` 只有在所有真实操作成功后才返回。任意失败抛异常，任务记为 FAILED、累加 attempts、保留错误；全部完成才 SUCCESS 并清理错误。
5. `POST /api/admin/search-sync/tasks/{id}/retry` 仅将 FAILED 任务重新入队。最近一百条任务仍从 `/api/admin/search-sync/tasks` 获取。

当前 TODO 会使手动消费的任务变为 FAILED，这是实际未完成状态。补完后重试即可。消费者在执行期间保留 PENDING，进程崩溃后重放；依赖固定 ID 与幂等操作。ES 成功而任务状态保存失败也会重放，不能把“恰好一次”作为保证。

为兼容现有任务表，每个笔记任务会同步这篇笔记的全部评论；单篇评论量明显增长后再拆评论级任务。新消费者只支持单实例串行，未提供多实例租约。业务在消费时继续更新会再入队，后续任务最终收敛到最新状态。

完成手动验收后可设置 `SEARCH_SYNC_ENABLED=true`，默认每 10 秒消费至多 20 条。你的旧 `DataSyncSchedule` 原有 ES 练习保留，通过 `SEARCH_LEGACY_SYNC_ENABLED=true` 单独启用，默认关闭，也遵守维护闸门。两种定时策略不要同时启用；旧练习不负责新任务表的完成状态。

原生 `NoteSearchService.upsert/delete` 保留了你的客户端写法和末尾的未实现异常。复用前需完成响应检查并移除成功路径上的未实现异常；不要直接删异常而跳过真实确认。Spring Data 写入/删除沿用你在本次会话中更新的实现，仍需你自行验收其真实 ES 响应和文档字段。

## 连续浏览

`POST /api/search/notes/cursor` 请求 `{ "query": { ...搜索条件, "page":1 }, "cursor":null }`；下一批原样提交 query，cursor 使用上次 nextCursor。返回 `items,nextCursor,hasMore,facets`。每次游标消费后令牌轮换，重放旧令牌返回 410；用游标更改条件返回 400。

客户端仅接触随机令牌，PIT ID、sort 值、查询条件在服务端内存保存。两分钟闲置过期；ES PIT 也需设置并续期 keep_alive=2m。返回响应中的最新 PIT ID。末页、切换搜索/页面时主动关闭；关闭失败会记日志并等服务端清理/ES 到期。`DELETE /api/search/notes/cursor/{token}` 可主动释放。重启后需重新搜索，当前不支持多实例共享游标。

`CursorBatch` 是 ES 方法返回给业务层的契约；after 必须是原始排序值，hasMore 应通过额外一条等实际结果判断。PIT 过期转换为 ApiException(GONE, ...)，要求客户端重新搜索。facets 请求不能忽略，应返回对应聚合。

尚未生成两万条数据或验证超过默认一万结果窗口，后续独立造数验收；没有替你实现深分页 DSL。

## 索引维护窗口

应用启动会通过 schema.sql 新建 `search_index_rebuild` 表并插入唯一的 ID=1 状态行（INSERT IGNORE，不覆盖已有进度），原有业务表与数据保留。已有库无须手工 ALTER。此任务没有连接你的实际库执行建表。

`GET /api/admin/search-indices/rebuild` 查询状态；POST 同一地址提交 `{ "action":"prepare", "version":"notes_v2" }` 或后续 action：

`IDLE → prepare → PREPARED → create → CREATED → backfill → BACKFILLED → verify → VERIFIED → switch → SWITCHED → resume → IDLE`

- prepare 等待本进程已进入的内容写请求/消费完成，持久化维护状态。随后笔记/评论写请求返回 503、同步消费暂停；读取继续。
- create 新建 `版本_notes` / `版本_comments`，只允许新版本；失败重试时核对已有索引后幂等继续，禁止覆盖旧版本。
- backfill 通过 MySQL 主键游标分批读取（100 篇/批），调用 ES TODO 写入；失败后仍为 CREATED，可用固定 ID 重放。
- verify 传入数据库公开笔记数、有效评论数；ES 方法必须核对真实 count、发布范围、日期/排序和样例查询，再返回 true。
- switch 只允许 VERIFIED；你需要让现有读/写路径统一使用别名，并在一个 aliases 请求里切换。原子切别名不代表整个迁移自动一致。
- 任一步失败保留原阶段和停写状态。进程重启也保持只读；到管理页可继续或 resume。
- resume 可以中止未完成的维护，也可在切换后恢复写入；只解除停写，不删除索引、不回滚别名。若已切换后又写入新数据，不能直接切回旧索引假定无更新损失。

本流程只协调单实例的 HTTP 内容写入与本项目消费者；维护期间不要通过 DBX、脚本或其他实例修改业务数据。切换 ES 成功但数据库进度保存失败时，重新执行必须核对真实别名状态，不能盲目覆盖。
