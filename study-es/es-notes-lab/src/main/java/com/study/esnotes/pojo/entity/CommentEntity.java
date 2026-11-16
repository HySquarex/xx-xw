package com.study.esnotes.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "note_comment")
public class CommentEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long noteId;
    private Long authorId;
    @TableField(exist = false)
    private String authorName;
    private Long rootId;
    private Long replyToCommentId;
    private String content;
    private Boolean deleted;
    private Instant createdAt;
}
