package com.study.esproject.pojo;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 收藏夹实体类
 * 用于管理用户的收藏内容
 * 
 * @author hanyangyang
 * @since 2026/1/1
 */
@Data
public class CollectionFolder {
    /**
     * 收藏夹唯一标识符
     */
    private Long id;
    
    /**
     * 用户ID
     */
    private Long userId;
    
    /**
     * 收藏夹名称
     */
    private String name;
    
    /**
     * 收藏夹描述
     */
    private String description;
    
    /**
     * 封面图片URL
     */
    private String coverImage;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
    
    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
    
    /**
     * 收藏夹内文章数量
     */
    private Integer articleCount;
    
    /**
     * 是否公开
     */
    private Boolean isPublic;
    
    /**
     * 收藏夹状态：NORMAL(正常)、DELETED(已删除)
     */
    private String status;
    
    /**
     * 收藏夹内的文章ID列表
     */
    private List<Long> articleIds;
}