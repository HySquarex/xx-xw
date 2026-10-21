package com.xx.i18n.common;

import lombok.Data;

/**
 * HTTP 统一响应契约。
 */
@Data
public class CommonResult<T> {

    private int code;

    private String msg;

    private T data;

    private String msgKey;

    private Object[] msgParams;

    /**
     * 构造业务成功响应。
     *
     * @param <T> 响应或数据元素类型
     * @param data data
     * @return 处理得到的success结果
     */
    public static <T> CommonResult<T> success(T data) {
        return new CommonResult<T>().setCode(0).setMsg("success").setData(data);
    }

    /**
     * 生成业务错误响应或触发静态文案示例。
     *
     * @param <T> 响应或数据元素类型
     * @param code 状态码或资源键
     * @param message 响应文案
     * @return 处理得到的error结果
     */
    public static <T> CommonResult<T> error(int code, String message) {
        return new CommonResult<T>().setCode(code).setMsg(message);
    }

}
