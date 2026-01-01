package com.study.esproject.pojo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文章评论
 * @author hanyangyang
 * @since 2026/1/1
 **/
@Data
public class Comment {
    private Long id;
    private Long articleId;
    private String content;
    private LocalDateTime createTime;
}
