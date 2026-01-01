package com.study.esproject.pojo;

import lombok.Data;

/**
 * @author hanyangyang
 * @since 2026/1/1
 **/
@Data
public class Article {
    private Long id;
    private String title;
    private String content;
    private String publishTime;
}
