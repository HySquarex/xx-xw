# 第一步接口与约定

## 通用约定

响应为 `{ "code": 0, "message": "操作成功", "data": ... }`。失败使用对应 HTTP 状态，并在 `data` 中提供可用的字段/命中明细。

实体 ID 输出为字符串，避免浏览器大整数精度问题；时间为 ISO 8601 UTC。笔记和评论分页从 `1` 开始，`size` 最大为 `100`，用于控制单次数据库响应大小。

写请求需要先 GET `/api/auth/csrf`，取返回的 `headerName` 与 `token` 作为请求头。登录成功或退出后重新获取令牌。登录用表单参数 `username`、`password`；其余写接口用 JSON。

## 身份与权限

| 接口 | 权限 | 行为 |
| --- | --- | --- |
| `GET /api/auth/csrf` | 访客 | 获取防伪令牌 |
| `POST /api/auth/login` | 访客 + 令牌 | 表单登录 |
| `POST /api/auth/logout` | 令牌 | 退出会话 |
| `GET /api/auth/me` | 登录 | 当前身份，无密码字段 |
| `GET /api/notes` | 访客 | 公开的最新笔记数据库列表 |
| `GET /api/notes/{id}` | 可见性检查 | 公开笔记；作者可读自己的草稿；不可见时 404 |
| `GET /api/me/notes` | 登录 | 自己的草稿和已发布笔记 |
| `POST /api/notes` | 登录 | 新建草稿 |
| `PUT /api/notes/{id}` | 作者 | 修改；已发布笔记重新检测 |
| `POST /api/notes/{id}/publish` | 作者 | 检测并发布；重复发布不重复入队 |
| `DELETE /api/notes/{id}` | 作者 | 逻辑删除并入队 |

笔记创建/编辑输入：

```json
{
  "title": "杭州周末徒步",
  "content": "今天去九溪走了一圈。",
  "category": "户外",
  "tags": ["杭州", "徒步"],
  "coverUrl": ""
}
```

身份、状态、计数不接受客户端赋值；未知字段返回 400。标题和分类按数据库列容量校验。草稿允许待修改内容，发布时命中返回 422，草稿和已发布的旧版本保持不变。

## 评论

| 接口 | 行为 |
| --- | --- |
| `GET /api/notes/{id}/comments?page=1&size=10` | 顶层评论，包括删除占位 |
| `GET /api/comments/{id}/replies?page=1&size=10` | 一个根评论的回复 |
| `POST /api/notes/{id}/comments` | 登录后评论，输入 `content`、可选 `replyToCommentId` |
| `DELETE /api/comments/{id}` | 只能删除自己的评论；重复删除不重复扣计数 |

只能评论已发布笔记，回复对象必须属于同一笔记。回复再回复仍归入原根评论。评论内容、评论数量和搜索同步任务在同一事务更新。

## 敏感词：管理员

基础路径 `/api/admin/sensitive-words`：GET 查询、POST 新增、PUT `/{id}` 编辑、DELETE `/{id}` 删除。

输入：`{ "word": "测试禁用词", "kind": "BLOCK", "category": "演示", "enabled": true }`。`kind` 为 `BLOCK` 或 `ALLOW`。同一类型不允许重复词语。

- `POST /reload`：重新构建并切换当前实例的匹配器。
- `GET /runtime`：当前启用数量、最近加载时间。
- `POST /check`：输入 `{ "text": "待检测文本" }`，返回命中数组。

命中结构：`{ "field": "text", "word": "…", "start": 2, "end": 7, "original": "…" }`，范围采用原始字符串 UTF-16、开始含结束不含。浏览器可直接用该范围选择文本。

规则保存/删除时先在数据库事务中尝试构建新实例，再提交并替换；构建或数据库失败时不替换旧实例。只加载本项目的规则，不启用默认邮箱、数字、网址、IP 检查。当前只支持单实例词库生效。

## ES 接口契约

`POST /api/search/notes` 输入：

```json
{ "keyword": "杭州 徒步", "page": 1, "size": 12 }
```

响应的 `data`：

```json
{
  "items": [{
    "noteId": "1",
    "title": "原始标题",
    "summary": "原始摘要",
    "authorName": "山野记录员",
    "tags": ["徒步"],
    "titleHighlights": ["<mark>徒步</mark>记录"],
    "contentHighlights": []
  }],
  "total": 1,
  "totalRelation": "eq",
  "page": 1,
  "size": 12
}
```

两套实现共用此接口和响应结构：`NoteSearchService` 使用原生 Java 客户端，`SpringDataNoteSearchService` 使用 Spring Data `ElasticsearchOperations`。在 `application.yml` 设置 `app.search.implementation`，或通过环境变量 `SEARCH_IMPLEMENTATION` 选择 `native`（默认）/`spring-data`，重启生效；不增加请求参数。

两套实现都只匹配 `PUBLISHED` 文档。关键词检索现有索引的 `authorName`、`title`、`content`，空关键词返回全部已发布文档；按相关度降序、`note_id` 降序稳定排序。摘要使用原始正文，高亮数组与原文分开，缺少高亮时返回空数组。前端只允许无属性的 `<mark>` 标签，其余 HTML 全部转义，高亮器同时使用 HTML 编码。

`total` 保持 long，`totalRelation` 保留 `eq`/`gte` 语义，`size` 始终是请求页大小。当前使用 from/size 分页，仍受 ES 结果窗口限制，尚未实现深分页。

`GET /api/admin/search-sync/tasks` 返回最近 100 条真实任务。第一步只保存任务，不启动消费器，不把未执行的 ES 操作标记为成功。
