package com.study.esnotes.common;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final Object details;

    /**
     * 创建具有明确 HTTP 状态的业务异常。
     *
     * @param status HTTP 状态
     * @param message 面向调用方的说明
     * @param details 补充信息
     */
    public ApiException(HttpStatus status, String message, Object details) {
        super(message);
        this.status = status;
        this.details = details;
    }

    /**
     * 获取异常状态。
     *
     * @return HTTP 状态
     */
    public HttpStatus status() {
        return status;
    }

    /**
     * 获取补充信息。
     *
     * @return 可序列化的错误明细
     */
    public Object details() {
        return details;
    }
}
