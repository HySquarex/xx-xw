package com.study.esproject.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 用户实体类
 * 用于表示平台用户信息
 * 
 * @author hanyangyang
 * @since 2026/1/1
 */
@Data
public class User {
    /**
     * 用户唯一标识符
     */
    private Long id;
    
    /**
     * 用户名（登录账号）
     */
    private String username;
    
    /**
     * 昵称
     */
    private String nickname;
    
    /**
     * 头像URL
     */
    private String avatar;
    
    /**
     * 邮箱
     */
    private String email;
    
    /**
     * 手机号
     */
    private String phone;
    
    /**
     * 性别：MALE(男)、FEMALE(女)、UNKNOWN(未知)
     */
    private String gender;
    
    /**
     * 生日
     */
    private String birthday;
    
    /**
     * 个人简介
     */
    private String bio;
    
    /**
     * 注册时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    private LocalDateTime registerTime;
    
    /**
     * 最后登录时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    private LocalDateTime lastLoginTime;
    
    /**
     * 用户状态：ACTIVE(活跃)、INACTIVE(不活跃)、BANNED(封禁)
     */
    private String status;
    
    /**
     * 关注数
     */
    private Integer followCount;
    
    /**
     * 粉丝数
     */
    private Integer followerCount;
    
    /**
     * 获赞数
     */
    private Integer likeCount;
    
    /**
     * 用户等级
     */
    private Integer level;
    
    /**
     * 用户积分
     */
    private Integer points;
    
    /**
     * 是否为认证用户
     */
    private Boolean isVerified;
    
    /**
     * 认证类型（个人认证、企业认证等）
     */
    private String verifiedType;
}