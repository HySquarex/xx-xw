package com.study.esnotes.comment;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.study.esnotes.mapper.CommentMapper;
import com.study.esnotes.pojo.entity.CommentEntity;
import com.study.esnotes.auth.CurrentUser;
import com.study.esnotes.common.ApiException;
import com.study.esnotes.common.PageResult;
import com.study.esnotes.note.NoteService;
import com.study.esnotes.sensitive.SensitiveService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommentService {
    private static final Logger log = LoggerFactory.getLogger(CommentService.class);
    private final CommentMapper mapper;
    private final NoteService notes;
    private final SensitiveService sensitive;

    /**
     * 创建评论服务。
     *
     * @param mapper 评论数据访问
     * @param notes 笔记服务
     * @param sensitive 内容检查服务
     */
    public CommentService(CommentMapper mapper, NoteService notes, SensitiveService sensitive) {
        this.mapper = mapper;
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
        CommentEntity entity = new CommentEntity();
        entity.setNoteId(noteId);
        entity.setAuthorId(actor.id());
        entity.setRootId(rootId);
        entity.setReplyToCommentId(input.replyToCommentId());
        entity.setContent(input.content());
        entity.setDeleted(false);
        entity.setCreatedAt(Instant.now());
        mapper.insert(entity);
        long id = entity.getId();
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
        if (rootId != null) {
            Comment root = find(rootId, false);
            if (root.noteId() != note.id() || root.rootId() != null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "评论楼层不正确", null);
            }
        }
        Page<CommentEntity> result = mapper.selectFloorPage(new Page<>(page, size), noteId, rootId);
        return new PageResult<>(result.getRecords().stream().map(this::map).toList(), result.getTotal(), page, size);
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
        mapper.update(Wrappers.<CommentEntity>lambdaUpdate().eq(CommentEntity::getId, id)
                .set(CommentEntity::getDeleted, true));
        notes.changeCommentCount(comment.noteId(), -1);
        log.info("评论已删除 id={} noteId={}", id, comment.noteId());
    }

    /**
     * 定位仍然可见的评论所在楼层页和回复页，删除的根楼层保留占位。
     *
     * @param noteId 笔记 ID
     * @param commentId 目标评论 ID
     * @param size 页面大小
     * @return 根楼层和分页位置
     */
    public CommentLocation locate(long noteId, long commentId, int size) {
        notes.visible(noteId, null);
        Comment comment = find(commentId, false);
        if (comment.noteId() != noteId || comment.deleted()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "评论不存在或已经删除", null);
        }
        long root = comment.rootId() == null ? comment.id() : comment.rootId();
        long floors = mapper.selectCount(Wrappers.<CommentEntity>lambdaQuery()
                .eq(CommentEntity::getNoteId, noteId).isNull(CommentEntity::getRootId).le(CommentEntity::getId, root));
        long replies = 0;
        if (comment.rootId() != null) {
            replies = mapper.selectCount(Wrappers.<CommentEntity>lambdaQuery()
                    .eq(CommentEntity::getNoteId, noteId).eq(CommentEntity::getRootId, root).le(CommentEntity::getId, commentId));
        }
        return new CommentLocation(String.valueOf(commentId), String.valueOf(root), (floors - 1) / size + 1,
                comment.rootId() == null ? 0 : (replies - 1) / size + 1);
    }

    public record CommentLocation(String commentId, String rootId, long rootPage, long replyPage) {
    }

    /**
     * 读取评论记录。
     *
     * @param id 评论 ID
     * @param lock 是否读取并锁定最新记录
     * @return 评论或删除占位
     */
    private Comment find(long id, boolean lock) {
        CommentEntity entity = mapper.selectDetail(id, lock);
        if (entity == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "评论不存在", null);
        }
        return map(entity);
    }

    /**
     * 映射评论并隐藏已删除正文。
     *
     * @param entity 评论实体
     * @return 评论对象
     */
    private Comment map(CommentEntity entity) {
        boolean deleted = entity.getDeleted();
        return new Comment(entity.getId(), entity.getNoteId(), entity.getAuthorId(), entity.getAuthorName(),
                entity.getRootId(), entity.getReplyToCommentId(), deleted ? "此评论已删除" : entity.getContent(),
                deleted, entity.getCreatedAt());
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
