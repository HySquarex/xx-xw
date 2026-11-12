package com.study.esnotes.note;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.study.esnotes.auth.CurrentUser;
import com.study.esnotes.common.ApiException;
import com.study.esnotes.common.PageResult;
import com.study.esnotes.search.SyncTaskService;
import com.study.esnotes.sensitive.SensitiveService;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoteService {
    private static final Logger log = LoggerFactory.getLogger(NoteService.class);
    private static final String SELECT = "SELECT n.*,u.nickname AS author_name FROM note n JOIN app_user u ON n.author_id=u.id ";
    private final JdbcClient jdbc;
    private final JdbcTemplate template;
    private final ObjectMapper json;
    private final SensitiveService sensitive;
    private final SyncTaskService tasks;

    /**
     * 创建笔记服务。
     *
     * @param jdbc 查询客户端
     * @param template 数据写入模板
     * @param json 标签序列化器
     * @param sensitive 敏感词检查
     * @param tasks 同步任务服务
     */
    public NoteService(JdbcClient jdbc, JdbcTemplate template, ObjectMapper json, SensitiveService sensitive, SyncTaskService tasks) {
        this.jdbc = jdbc;
        this.template = template;
        this.json = json;
        this.sensitive = sensitive;
        this.tasks = tasks;
    }

    /**
     * 保存只对作者可见的草稿。
     *
     * @param actor 当前作者
     * @param input 笔记内容
     * @return 保存的草稿
     */
    @Transactional
    public Note create(CurrentUser actor, NoteInput input) {
        Timestamp now = Timestamp.from(Instant.now());
        var values = new MapSqlParameterSource().addValue("author_id", actor.id()).addValue("title", input.title())
                .addValue("content", input.content()).addValue("category", input.category()).addValue("tags", writeTags(input.tags()))
                .addValue("cover_url", input.coverUrl()).addValue("status", "DRAFT").addValue("comment_count", 0)
                .addValue("created_at", now).addValue("updated_at", now);
        long id = new SimpleJdbcInsert(template).withTableName("note").usingGeneratedKeyColumns("id")
                .usingColumns("author_id", "title", "content", "category", "tags", "cover_url", "status", "comment_count", "created_at", "updated_at")
                .executeAndReturnKey(values).longValue();
        log.info("草稿已保存 noteId={} authorId={}", id, actor.id());
        return find(id, false);
    }

    /**
     * 更新自己的笔记，已发布内容通过检测后才覆盖。
     *
     * @param id 笔记 ID
     * @param actor 当前作者
     * @param input 新内容
     * @return 更新后的笔记
     */
    @Transactional
    public Note update(long id, CurrentUser actor, NoteInput input) {
        Note existing = owned(id, actor);
        if (existing.status().equals("PUBLISHED")) {
            requirePublishable(input.title(), input.content(), input.category(), input.tags());
        }
        jdbc.sql("UPDATE note SET title=:title,content=:content,category=:category,tags=:tags,cover_url=:cover,updated_at=:now WHERE id=:id")
                .param("title", input.title()).param("content", input.content()).param("category", input.category())
                .param("tags", writeTags(input.tags())).param("cover", input.coverUrl())
                .param("now", Timestamp.from(Instant.now())).param("id", id).update();
        if (existing.status().equals("PUBLISHED")) {
            tasks.enqueue(id);
        }
        log.info("笔记已更新 noteId={} status={}", id, existing.status());
        return find(id, false);
    }

    /**
     * 检测并发布草稿，已发布笔记不重复产生发布任务。
     *
     * @param id 笔记 ID
     * @param actor 当前作者
     * @return 已发布笔记
     */
    @Transactional
    public Note publish(long id, CurrentUser actor) {
        Note note = owned(id, actor);
        if (note.status().equals("PUBLISHED")) {
            return note;
        }
        requirePublishable(note.title(), note.content(), note.category(), note.tags());
        jdbc.sql("UPDATE note SET status='PUBLISHED',published_at=:now,updated_at=:now WHERE id=:id")
                .param("now", Timestamp.from(Instant.now())).param("id", id).update();
        tasks.enqueue(id);
        log.info("笔记已发布并记录待同步任务 noteId={}", id);
        return find(id, false);
    }

    /**
     * 逻辑删除自己的笔记并记录索引清理任务。
     *
     * @param id 笔记 ID
     * @param actor 当前作者
     */
    @Transactional
    public void delete(long id, CurrentUser actor) {
        owned(id, actor);
        jdbc.sql("UPDATE note SET status='DELETED',updated_at=:now WHERE id=:id")
                .param("now", Timestamp.from(Instant.now())).param("id", id).update();
        tasks.enqueue(id);
        log.info("笔记已删除 noteId={}", id);
    }

    /**
     * 查询公开笔记或当前作者自己的草稿。
     *
     * @param id 笔记 ID
     * @param actor 当前用户，访客为空
     * @return 可见笔记
     */
    public Note visible(long id, CurrentUser actor) {
        Note note = find(id, false);
        if (!note.status().equals("PUBLISHED") && (actor == null || actor.id() != note.authorId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "笔记不存在", null);
        }
        return note;
    }

    /**
     * 分页查询最新笔记或自己的笔记。
     *
     * @param authorId 作者 ID，公开列表为空
     * @param page 从一开始的页码
     * @param size 每页数量
     * @return 分页结果；此入口是数据库列表，不提供全文搜索
     */
    public PageResult<Note> list(Long authorId, int page, int size) {
        String condition = "WHERE n.status='PUBLISHED'";
        if (authorId != null) {
            condition = "WHERE n.status<>'DELETED' AND n.author_id=:author";
        }
        var query = jdbc.sql(SELECT + condition + " ORDER BY n.created_at DESC,n.id DESC LIMIT :size OFFSET :offset")
                .param("size", size).param("offset", (long) (page - 1) * size);
        var count = jdbc.sql("SELECT COUNT(*) FROM note n " + condition);
        if (authorId != null) {
            query.param("author", authorId);
            count.param("author", authorId);
        }
        return new PageResult<>(query.query(this::map).list(), count.query(Long.class).single(), page, size);
    }

    /**
     * 为评论事务锁定并确认已发布笔记。
     *
     * @param id 笔记 ID
     * @return 已发布的笔记
     */
    public Note requirePublishedForUpdate(long id) {
        Note note = find(id, true);
        if (!note.status().equals("PUBLISHED")) {
            throw new ApiException(HttpStatus.NOT_FOUND, "笔记不存在", null);
        }
        return note;
    }

    /**
     * 在持有笔记锁的事务中更新评论计数及索引任务。
     *
     * @param id 笔记 ID
     * @param delta 评论数量变化
     */
    public void changeCommentCount(long id, int delta) {
        jdbc.sql("UPDATE note SET comment_count=comment_count+:delta,updated_at=:now WHERE id=:id")
                .param("delta", delta).param("now", Timestamp.from(Instant.now())).param("id", id).update();
        tasks.enqueue(id);
    }

    /**
     * 锁定并检查笔记归属。
     *
     * @param id 笔记 ID
     * @param actor 当前用户
     * @return 归属于用户的笔记
     */
    private Note owned(long id, CurrentUser actor) {
        Note note = find(id, true);
        if (note.authorId() != actor.id()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "只能操作自己的笔记", null);
        }
        return note;
    }

    /**
     * 从主数据库读取有效笔记。
     *
     * @param id 笔记 ID
     * @param lock 是否持有行锁
     * @return 笔记数据
     */
    private Note find(long id, boolean lock) {
        String sql = SELECT + "WHERE n.id=:id AND n.status<>'DELETED'";
        if (lock) {
            sql += " FOR UPDATE";
        }
        return jdbc.sql(sql).param("id", id).query(this::map).optional()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "笔记不存在", null));
    }

    /**
     * 映射数据库记录。
     *
     * @param rs 数据记录
     * @param row 当前行号
     * @return 笔记对象
     * @throws SQLException 读取失败
     */
    private Note map(ResultSet rs, int row) throws SQLException {
        Timestamp published = rs.getTimestamp("published_at");
        try {
            return new Note(rs.getLong("id"), rs.getLong("author_id"), rs.getString("author_name"),
                    rs.getString("title"), rs.getString("content"), rs.getString("category"),
                    json.readValue(rs.getString("tags"), new TypeReference<List<String>>() { }), rs.getString("cover_url"),
                    rs.getString("status"), rs.getInt("comment_count"), published == null ? null : published.toInstant(),
                    rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("笔记标签数据无法解析", exception);
        }
    }

    /**
     * 序列化标签供数据库保存。
     *
     * @param tags 标签
     * @return JSON 数组
     */
    private String writeTags(List<String> tags) {
        try {
            return json.writeValueAsString(tags);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("标签序列化失败", exception);
        }
    }

    /**
     * 检查发布后可见的文字字段。
     *
     * @param title 标题
     * @param content 正文
     * @param category 分类
     * @param tags 标签
     */
    private void requirePublishable(String title, String content, String category, List<String> tags) {
        sensitive.requireClean("title", title);
        sensitive.requireClean("content", content);
        sensitive.requireClean("category", category);
        for (String tag : tags) {
            sensitive.requireClean("tags", tag);
        }
    }
}
