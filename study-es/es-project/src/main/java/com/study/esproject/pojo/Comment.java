package com.study.esproject.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章评论实体类
 * 用于表示文章的评论信息，支持多级评论
 * 
 * @author hanyangyang
 * @since 2026/1/1
 */
@Data
public class Comment {
    /**
     * 评论唯一标识符
     */
    private Long id;
    
    /**
     * 关联的文章ID
     */
    private Long articleId;
    
    /**
     * 评论内容
     */
    private String content;
    
    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    private LocalDateTime createTime;
    
    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    private LocalDateTime updateTime;
    
    /**
     * 评论者ID
     */
    private Long userId;
    
    /**
     * 评论者昵称
     */
    private String userName;
    
    /**
     * 评论者头像URL
     */
    private String userAvatar;
    
    /**
     * 父评论ID（用于多级评论）
     */
    private Long parentId;
    
    /**
     * 回复的目标用户ID
     */
    private Long replyToUserId;
    
    /**
     * 回复的目标用户昵称
     */
    private String replyToUserName;
    
    /**
     * 点赞数
     */
    private Integer likeCount;
    
    /**
     * 评论状态：NORMAL(正常)、DELETED(已删除)
     */
    private String status;
    
    /**
     * 子评论列表（用于展示回复）
     */
    private List<Comment> replies;
}
