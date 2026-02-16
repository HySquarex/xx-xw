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
 * 文章实体类
 * 用于表示小红书类型的文章笔记
 * 包含文章的基本信息、状态、统计数据等
 * 
 * @author hanyangyang
 * @since 2026/1/1
 */
@Data
public class Article {
    /**
     * 文章唯一标识符
     */
    private Long id;
    
    /**
     * 文章标题
     */
    private String title;
    
    /**
     * 文章内容
     */
    private String content;
    
    /**
     * 发布时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    private LocalDateTime publishTime;
    
    /**
     * 最后更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    private LocalDateTime updateTime;
    
    /**
     * 作者ID
     */
    private Long authorId;
    
    /**
     * 作者昵称
     */
    private String authorName;
    
    /**
     * 文章封面图片URL
     */
    private String coverImage;
    
    /**
     * 文章标签列表
     */
    private List<String> tags;
    
    /**
     * 文章分类
     */
    private String category;
    
    /**
     * 文章状态：DRAFT(草稿)、PUBLISHED(已发布)、DELETED(已删除)
     */
    private String status;
    
    /**
     * 是否置顶
     */
    private Boolean isTop;
    
    /**
     * 点赞数
     */
    private Integer likeCount;
    
    /**
     * 收藏数
     */
    private Integer collectCount;
    
    /**
     * 评论数
     */
    private Integer commentCount;
    
    /**
     * 浏览数
     */
    private Integer viewCount;
    
    /**
     * 文章摘要/简介
     */
    private String summary;
    
    /**
     * 是否允许评论
     */
    private Boolean allowComment;
    
    /**
     * 文章来源（原创/转载）
     */
    private String sourceType;
    
    /**
     * 关联的商品链接列表
     */
    private List<String> productLinks;
    
    /**
     * 文章可见性：PUBLIC(公开)、PRIVATE(私密)、FRIENDS(好友可见)
     */
    private String visibility;
}
