package com.study.esproject.common;

/**
 * Elasticsearch索引常量类
 * 定义项目中使用的各种ES索引名称
 * 
 * @author hanyangyang
 * @since 2026/1/1
 */
public class EsIndexConstant {
    /**
     * 文章索引
     */
    public static final String INDEX_ARTICLE = "article";
    
    /**
     * 评论索引
     */
    public static final String INDEX_COMMENT = "comment";
    
    /**
     * 用户索引
     */
    public static final String INDEX_USER = "user";
    
    /**
     * 敏感词索引
     */
    public static final String INDEX_SENSITIVE_WORD = "sensitive_word";
    
    /**
     * 收藏夹索引
     */
    public static final String INDEX_COLLECTION_FOLDER = "collection_folder";
    
    /**
     * 默认分页大小
     */
    public static final int DEFAULT_PAGE_SIZE = 10;
    
    /**
     * 最大分页大小
     */
    public static final int MAX_PAGE_SIZE = 100;
}
