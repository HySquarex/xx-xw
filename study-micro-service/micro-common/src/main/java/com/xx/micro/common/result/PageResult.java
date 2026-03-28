package com.xx.micro.common.result;

import lombok.Data;

import java.io.Serializable;

/**
 * 分页结果封装类
 * <p>
 * 用于封装分页查询的结果数据
 * </p>
 *
 * @param <T> 数据类型
 */
@Data
public class PageResult<T> implements Serializable {

    /**
     * 当前页码
     */
    private Long pageNum;

    /**
     * 每页记录数
     */
    private Long pageSize;

    /**
     * 总记录数
     */
    private Long total;

    /**
     * 总页数
     */
    private Long pages;

    /**
     * 数据列表
     */
    private T list;

    /**
     * 构造函数
     *
     * @param list     数据列表
     * @param total    总记录数
     * @param pageNum  当前页码
     * @param pageSize 每页记录数
     */
    public PageResult(T list, Long total, Long pageNum, Long pageSize) {
        this.list = list;
        this.total = total;
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        // 计算总页数
        this.pages = (total + pageSize - 1) / pageSize;
    }
}
