package com.study.esnotes.comment;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.study.esnotes.auth.CurrentUser;
import com.study.esnotes.common.ApiException;
import com.study.esnotes.common.PageResult;
import com.study.esnotes.note.NoteService;
import com.study.esnotes.sensitive.SensitiveService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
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
public class CommentService {
    private static final Logger log = LoggerFactory.getLogger(CommentService.class);
    private static final String SELECT = "SELECT c.*,u.nickname AS author_name FROM note_comment c JOIN app_user u ON c.author_id=u.id ";
    private final JdbcClient jdbc;
    private final JdbcTemplate template;
    private final NoteService notes;
    private final SensitiveService sensitive;

    /**
     * 创建评论服务。
     *
     * @param jdbc 数据查询客户端
     * @param template 写入模板
     * @param notes 笔记服务
     * @param sensitive 内容检查服务
     */
    public CommentService(JdbcClient jdbc, JdbcTemplate template, NoteService notes, SensitiveService sensitive) {
        this.jdbc = jdbc;
        this.template = template;
        this.notes = notes;
        this.sensitive = sensitive;
    }

    /**
     * 对已发布笔记发表评论或回复。
     *
     * @param noteId 笔记 ID
     * @param actor 当前作者
     * @param input 评论内容及回复对象
     * @return 新评论
     */
    @Transactional
    public Comment create(long noteId, CurrentUser actor, CommentInput input) {
        notes.requirePublishedForUpdate(noteId);
        sensitive.requireClean("content", input.content());
        Long rootId = null;
        if (input.replyToCommentId() != null) {
            Comment parent = find(input.replyToCommentId(), false);
            if (parent.noteId() != noteId || parent.deleted()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "回复对象不属于此笔记或已经删除", null);
            }
            rootId = parent.rootId() == null ? parent.id() : parent.rootId();
        }
        var values = new MapSqlParameterSource().addValue("note_id", noteId).addValue("author_id", actor.id())
                .addValue("root_id", rootId).addValue("reply_to_comment_id", input.replyToCommentId())
                .addValue("content", input.content()).addValue("deleted", false).addValue("created_at", Timestamp.from(Instant.now()));
        long id = new SimpleJdbcInsert(template).withTableName("note_comment").usingGeneratedKeyColumns("id")
                .usingColumns("note_id", "author_id", "root_id", "reply_to_comment_id", "content", "deleted", "created_at")
                .executeAndReturnKey(values).longValue();
        notes.changeCommentCount(noteId, 1);
        log.info("评论已发表 id={} noteId={} rootId={}", id, noteId, rootId);
        return find(id, false);
    }

    /**
     * 按楼层分页读取评论，保留已删除占位。
     *
     * @param noteId 笔记 ID
     * @param rootId 根评论 ID，顶层列表为空
     * @param page 页码
     * @param size 每页数量
     * @return 评论分页
     */
    public PageResult<Comment> list(long noteId, Long rootId, int page, int size) {
        var note = notes.visible(noteId, null);
        String where = "WHERE c.note_id=:note AND c.root_id IS NULL";
        if (rootId != null) {
            Comment root = find(rootId, false);
            if (root.noteId() != note.id() || root.rootId() != null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "评论楼层不正确", null);
            }
            where = "WHERE c.note_id=:note AND c.root_id=:root";
        }
        var query = jdbc.sql(SELECT + where + " ORDER BY c.id ASC LIMIT :size OFFSET :offset")
                .param("note", noteId).param("size", size).param("offset", (long) (page - 1) * size);
        var count = jdbc.sql("SELECT COUNT(*) FROM note_comment c " + where).param("note", noteId);
        if (rootId != null) {
            query.param("root", rootId);
            count.param("root", rootId);
        }
        return new PageResult<>(query.query(this::map).list(), count.query(Long.class).single(), page, size);
    }

    /**
     * 根据根评论查询回复。
     *
     * @param id 根评论 ID
     * @param page 页码
     * @param size 每页数量
     * @return 回复分页
     */
    public PageResult<Comment> replies(long id, int page, int size) {
        Comment root = find(id, false);
        return list(root.noteId(), id, page, size);
    }

    /**
     * 删除自己的评论，重复删除不重复减少计数。
     *
     * @param id 评论 ID
     * @param actor 当前作者
     */
    @Transactional
    public void delete(long id, CurrentUser actor) {
        Comment initial = find(id, false);
        notes.requirePublishedForUpdate(initial.noteId());
        Comment comment = find(id, true);
        if (comment.authorId() != actor.id()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "只能删除自己的评论", null);
        }
        if (comment.deleted()) {
            return;
        }
        jdbc.sql("UPDATE note_comment SET deleted=TRUE WHERE id=:id").param("id", id).update();
        notes.changeCommentCount(comment.noteId(), -1);
        log.info("评论已删除 id={} noteId={}", id, comment.noteId());
    }

    /**
     * 读取评论记录。
     *
     * @param id 评论 ID
     * @param lock 是否读取并锁定最新记录
     * @return 评论或删除占位
     */
    private Comment find(long id, boolean lock) {
        String sql = SELECT + "WHERE c.id=:id";
        if (lock) {
            sql += " FOR UPDATE";
        }
        return jdbc.sql(sql).param("id", id).query(this::map).optional()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "评论不存在", null));
    }

    /**
     * 映射评论并隐藏已删除正文。
     *
     * @param rs 数据记录
     * @param row 行号
     * @return 评论对象
     * @throws SQLException 读取失败
     */
    private Comment map(ResultSet rs, int row) throws SQLException {
        boolean deleted = rs.getBoolean("deleted");
        return new Comment(rs.getLong("id"), rs.getLong("note_id"), rs.getLong("author_id"), rs.getString("author_name"),
                (Long) rs.getObject("root_id"), (Long) rs.getObject("reply_to_comment_id"),
                deleted ? "此评论已删除" : rs.getString("content"), deleted, rs.getTimestamp("created_at").toInstant());
    }

    public record CommentInput(@NotBlank @Size(max = 4000) String content, Long replyToCommentId) {
    }

    public record Comment(@JsonFormat(shape = JsonFormat.Shape.STRING) long id,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) long noteId,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) long authorId, String authorName,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) Long rootId,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) Long replyToCommentId,
                          String content, boolean deleted, Instant createdAt) {
    }
}
