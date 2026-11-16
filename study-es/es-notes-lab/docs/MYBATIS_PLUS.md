# MyBatis-Plus 数据访问

本次使用 MyBatis-Plus 3.5.15 的 Spring Boot 3 starter，另引入同版本 `mybatis-plus-jsqlparser` 以启用分页。原有接口和数据库表结构保持不变，无需重新导入数据。

## 代码入口

| 位置 | 用途 |
| --- | --- |
| `config/MybatisPlusConfig.java` | 扫描 Mapper，注册 MySQL 分页拦截器 |
| `pojo/entity/*Entity.java` | 五张表的持久化实体，自增主键回填 |
| `mapper/*Mapper.java` | 继承 `BaseMapper`，提供单表 CRUD 及自定义查询入口 |
| `resources/mapper/NoteMapper.xml` | 笔记关联作者、可见性、行锁、同步分页 |
| `resources/mapper/CommentMapper.xml` | 评论关联作者、楼层分页、行锁 |

接口继续使用原有 `Note`、评论等 DTO。实体用于表映射，避免联表昵称和接口序列化注解影响持久化。

## 查询与写入

单表查询使用 `Wrappers.lambdaQuery()`，例如按用户名查询账号；新增和编辑分别使用 `insert`、`updateById`。实体主键使用 `IdType.AUTO`，插入后读取 `entity.getId()`。

公开笔记、我的笔记和评论列表通过 `Page` 传入页码、页大小，由插件生成分页与总数 SQL。关联昵称、动态状态条件和 `FOR UPDATE` 留在 XML 中，方便直接查看实际 SQL。原有权限检查、锁顺序、逻辑删除和事务边界保持不变。

`NoteService.updatedSince(updatedAt, page, size)` 为同步任务提供数据库分页，按 `updated_at, id` 排序，包含草稿、发布和删除状态，不额外查询总数。任务每轮使用递增页码，修复了原来 offset 固定导致重复读取第一页的问题。并发更新期间的同步游标与一致性仍属于后续 ES 同步练习。

## 映射约定

- 数据库下划线列名映射为 Java 驼峰属性；任务管理接口继续使用原来的下划线 Map 键，保留值为 null 的键。
- 笔记标签使用 `JacksonTypeHandler` 保存和读取 JSON 数组，包含引号和 Unicode 的标签可往返。
- 笔记沿用当前 DTO 的 `LocalDateTime`，按 datasource 的 UTC 会话约定生成时间；其他原有 `Instant` 字段保持不变。
- 封面允许编辑时明确写入 null；发布、删除和评论计数使用 Wrapper 只更新指定列，避免清空封面或覆盖其他字段。
- 保留当前 `Note.authorName` 的 `@Transient`，所以昵称能参与内部映射，但不在笔记 JSON 中输出。
- 词库仍在事务成功后替换内存快照；内容变更与同步任务仍在同一事务提交。

## 验证与范围

7 项临时集成测试在独立 MySQL 8.0 空库通过，详见 `VERIFICATION.md`。按约定删除临时测试源码，不保留测试容器。

本次没有执行真实 ES 索引初始化、搜索或 Bulk。`NoteDocument.fromNote()` 当前仍返回 null，Bulk update 也尚未设置文档 `_id`；这些现有 ES 练习代码由你继续完成。
