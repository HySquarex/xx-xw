package com.xx.i18n.common;

import lombok.Getter;

/**
 * 带资源键的业务异常，由 Web 层按照请求语言解析。
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    private final String messageKey;

    private final Object[] arguments;

    /**
     * 创建 BusinessException 实例。
     *
     * @param code 状态码或资源键
     * @param messageKey 文案资源键
     * @param arguments 文案占位参数
     */
    public BusinessException(int code, String messageKey, Object... arguments) {
        super(messageKey + ": " + java.util.Arrays.toString(arguments));
        this.code = code;
        this.messageKey = messageKey;
        this.arguments = arguments;
    }
}
