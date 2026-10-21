package com.xx.i18n.framework.i18n.web;

import com.xx.i18n.common.BusinessException;
import com.xx.i18n.common.CommonResult;
import com.xx.i18n.framework.i18n.core.LocaleContextHolder;
import jakarta.validation.ConstraintViolationException;
import org.springframework.context.MessageSource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import lombok.extern.slf4j.Slf4j;

/**
 * 统一处理业务和输入异常，资源键在响应边界解析。
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    private final MessageSource source;

    /**
     * 创建 GlobalExceptionHandler 实例。
     *
     * @param source 源语言或消息资源
     */
    public GlobalExceptionHandler(MessageSource source) {
        this.source = source;
    }

    /**
     * 按当前语言解析业务异常并返回响应。
     *
     * @param exception 待处理异常
     * @return 处理得到的business结果
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<CommonResult<Void>> business(BusinessException exception) {
        String message = source.getMessage(exception.getMessageKey(), exception.getArguments(), exception.getMessageKey(), LocaleContextHolder.getLocale());
        return ResponseEntity.badRequest().body(CommonResult.<Void>error(exception.getCode(), message).setMsgKey(exception.getMessageKey()).setMsgParams(exception.getArguments()));
    }

    /**
     * 将参数校验异常转换为统一响应。
     *
     * @param exception 待处理异常
     * @return 处理得到的validation结果
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<CommonResult<Void>> validation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getAllErrors().getFirst().getDefaultMessage();
        return ResponseEntity.badRequest().body(CommonResult.error(400, message));
    }

    /**
     * 将非法输入转换为请求错误响应。
     *
     * @param exception 待处理异常
     * @return 处理得到的bad request结果
     */
    @ExceptionHandler({ IllegalArgumentException.class, ConstraintViolationException.class, HttpMessageNotReadableException.class })
    public ResponseEntity<CommonResult<Void>> badRequest(Exception exception) {
        return ResponseEntity.badRequest().body(CommonResult.error(400, exception.getMessage()));
    }

    /**
     * 记录未预期异常并返回通用错误文案。
     *
     * @param exception 待处理异常
     * @return 处理得到的unexpected结果
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<CommonResult<Void>> unexpected(Exception exception) {
        log.error("Unhandled request failure", exception);
        String message = source.getMessage("error.internal", null, "Internal error", LocaleContextHolder.getLocale());
        return ResponseEntity.internalServerError().body(CommonResult.error(500, message));
    }
}
