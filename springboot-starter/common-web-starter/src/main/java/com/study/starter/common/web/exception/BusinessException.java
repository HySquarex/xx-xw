package com.study.starter.common.web.exception;

/**
 * @author hanyangyang
 * @since 2026/1/1
 **/
public class BusinessException extends RuntimeException{
    public BusinessException() {
        super();
    }

    public BusinessException(String message) {
        super(message);
    }
}
