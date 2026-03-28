package com.xx.micro.common.result;

import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应结果封装类
 * <p>
 * 用于封装所有 HTTP 请求的响应数据，包含状态码、消息和数据体
 * </p>
 *
 * @param <T> 数据类型
 */
@Data
public class Result<T> implements Serializable {

    /**
     * 状态码：200 表示成功，其他表示失败
     */
    private Integer code;

    /**
     * 响应消息
     */
    private String message;

    /**
     * 响应数据
     */
    private T data;

    /**
     * 私有构造函数，强制使用静态方法构建
     */
    private Result() {
    }

    /**
     * 构建成功响应（无数据）
     *
     * @return 成功响应
     */
    public static <T> Result<T> success() {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage("操作成功");
        return result;
    }

    /**
     * 构建成功响应（带数据）
     *
     * @param data 数据
     * @return 成功响应
     */
    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage("操作成功");
        result.setData(data);
        return result;
    }

    /**
     * 构建成功响应（带自定义消息和数据）
     *
     * @param message 消息
     * @param data    数据
     * @return 成功响应
     */
    public static <T> Result<T> success(String message, T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage(message);
        result.setData(data);
        return result;
    }

    /**
     * 构建失败响应
     *
     * @param message 错误消息
     * @return 失败响应
     */
    public static <T> Result<T> error(String message) {
        Result<T> result = new Result<>();
        result.setCode(500);
        result.setMessage(message);
        return result;
    }

    /**
     * 构建失败响应（带状态码）
     *
     * @param code    状态码
     * @param message 错误消息
     * @return 失败响应
     */
    public static <T> Result<T> error(Integer code, String message) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        return result;
    }

    /**
     * 判断是否成功
     *
     * @return true-成功，false-失败
     */
    public boolean isSuccess() {
        return this.code != null && this.code == 200;
    }
}
