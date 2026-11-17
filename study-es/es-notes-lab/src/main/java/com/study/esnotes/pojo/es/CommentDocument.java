package com.study.esnotes.pojo.es;

import com.study.esnotes.pojo.entity.CommentEntity;
import java.time.Instant;

public record CommentDocument(long commentId, long noteId, long authorId, String authorName,
                              Long rootId, Long replyToCommentId, String content, boolean deleted, Instant createdAt) {
    /**
     * 构造评论同步文档，删除记录仅用于删除 ES 文档，不携带旧正文。
     *
     * @param entity 数据库最新评论，包含作者昵称
     * @return 评论文档
     */
    public static CommentDocument from(CommentEntity entity) {
        return new CommentDocument(entity.getId(), entity.getNoteId(), entity.getAuthorId(), entity.getAuthorName(),
                entity.getRootId(), entity.getReplyToCommentId(), entity.getDeleted() ? "" : entity.getContent(),
                entity.getDeleted(), entity.getCreatedAt());
    }
}
