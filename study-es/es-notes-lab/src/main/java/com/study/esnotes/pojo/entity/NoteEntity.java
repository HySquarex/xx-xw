package com.study.esnotes.pojo.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "note", autoResultMap = true)
public class NoteEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long authorId;
    @TableField(exist = false)
    private String authorName;
    private String title;
    private String content;
    private String category;
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> tags;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String coverUrl;
    private String status;
    private Integer commentCount;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
