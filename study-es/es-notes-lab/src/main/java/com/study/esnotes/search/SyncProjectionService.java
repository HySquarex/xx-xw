package com.study.esnotes.search;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.study.esnotes.mapper.CommentMapper;
import com.study.esnotes.mapper.NoteMapper;
import com.study.esnotes.note.Note;
import com.study.esnotes.pojo.entity.CommentEntity;
import com.study.esnotes.pojo.entity.NoteEntity;
import com.study.esnotes.pojo.es.CommentDocument;
import com.study.esnotes.pojo.es.NoteDocument;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SyncProjectionService {
    private final NoteMapper notes;
    private final CommentMapper comments;

    /**
     * 创建数据库搜索投影服务。
     *
     * @param notes 笔记数据访问
     * @param comments 评论数据访问
     */
    public SyncProjectionService(NoteMapper notes, CommentMapper comments) {
        this.notes = notes;
        this.comments = comments;
    }

    /**
     * 在同一个数据库快照中读取笔记和全部评论，保留删除状态供索引清理。
     *
     * @param noteId 笔记 ID
     * @return 最新投影；数据不存在时需要从 ES 删除对应笔记
     */
    @Transactional(readOnly = true)
    public Projection load(long noteId) {
        NoteEntity entity = notes.selectSyncDetail(noteId);
        NoteDocument document = null;
        if (entity != null) {
            Note note = new Note(entity.getId(), entity.getAuthorId(), entity.getAuthorName(), entity.getTitle(),
                    entity.getContent(), entity.getCategory(), entity.getTags(), entity.getCoverUrl(), entity.getStatus(),
                    entity.getCommentCount(), entity.getPublishedAt(), entity.getCreatedAt(), entity.getUpdatedAt());
            document = NoteDocument.fromNote(note, entity.getAuthorName());
        }
        // shortcut: 每个笔记任务重新同步全部评论；单篇评论规模明显增长后改为评论级任务。
        List<CommentDocument> items = comments.selectSyncComments(noteId).stream().map(CommentDocument::from).toList();
        return new Projection(noteId, document, entity != null && "PUBLISHED".equals(entity.getStatus()), items);
    }

    /**
     * 用主键游标读取下一批笔记 ID，包含所有状态。
     *
     * @param afterId 已读的最大 ID
     * @param size 批次大小
     * @return 递增的笔记 ID
     */
    public List<Long> idsAfter(long afterId, int size) {
        return notes.selectList(Wrappers.<NoteEntity>lambdaQuery().select(NoteEntity::getId)
                .gt(NoteEntity::getId, afterId).orderByAsc(NoteEntity::getId).last("LIMIT " + size))
                .stream().map(NoteEntity::getId).toList();
    }

    /**
     * 统计当前公开笔记。
     *
     * @return 应有的笔记文档数
     */
    public long publishedNotes() {
        return notes.selectCount(Wrappers.<NoteEntity>lambdaQuery().eq(NoteEntity::getStatus, "PUBLISHED"));
    }

    /**
     * 统计公开笔记中的有效评论。
     *
     * @return 应有的评论文档数
     */
    public long publishedComments() {
        return comments.countPublishedComments();
    }

    public record Projection(long noteId, NoteDocument note, boolean published, List<CommentDocument> comments) {
    }
}
