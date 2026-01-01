package com.study.starter.common.web.base;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

/**
 * @author hanyangyang
 * @since 2026/1/1
 **/
@Data
@Builder
public class R<T> implements Serializable {
    static final int SUCCESS_CODE=0;
    static final int FAIL_CODE=-1;
    static final String SUCCESS_DEFAULT_MSG = "成功";
    static final String FAIL_DEFAULT_MSG = "成功";

    private static final long serialVersionUID = 8666333297129165228L;
    private Integer code;
    private String msg;
    private T data;

    public static R success(){
        return R.builder().code(SUCCESS_CODE).msg(SUCCESS_DEFAULT_MSG).build();
    }

    public static <T> R success(T data){
        return R.builder().code(SUCCESS_CODE).msg(SUCCESS_DEFAULT_MSG).data(data).build();
    }

    public static R fail(){
        return R.builder().code(FAIL_CODE).msg(FAIL_DEFAULT_MSG).build();
    }

    public static R fail(String msg){
        return R.builder().code(FAIL_CODE).msg(msg).build();
    }
}
