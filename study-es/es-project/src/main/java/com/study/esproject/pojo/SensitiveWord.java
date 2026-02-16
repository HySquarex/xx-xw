package com.study.esproject.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 敏感词实体类
 * 用于管理平台的敏感词库
 * 
 * @author hanyangyang
 * @since 2026/1/1
 */
@Data
public class SensitiveWord {
    /**
     * 敏感词唯一标识符
     */
    private Long id;
    
    /**
     * 敏感词内容
     */
    private String word;
    
    /**
     * 敏感词类型：POLITICAL(政治)、VIOLENCE(暴力)、SEXUAL(色情)、ADVERTISING(广告)、OTHER(其他)
     */
    private String type;
    
    /**
     * 替换词（用于替换敏感词）
     */
    private String replacement;
    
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
     * 创建者ID
     */
    private Long creatorId;
    
    /**
     * 状态：ENABLED(启用)、DISABLED(禁用)
     */
    private String status;
    
    /**
     * 敏感级别：LOW(低)、MEDIUM(中)、HIGH(高)
     */
    private String level;
}