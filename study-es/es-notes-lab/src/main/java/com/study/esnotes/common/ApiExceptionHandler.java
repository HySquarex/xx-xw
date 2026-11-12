package com.study.esnotes.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.ErrorResponse;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /**
     * 转换业务异常为响应。
     *
     * @param exception 业务异常
     * @return 带错误明细的响应
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Object>> business(ApiException exception) {
        return ResponseEntity.status(exception.status()).body(
                new ApiResponse<>(exception.status().value(), exception.getMessage(), exception.details()));
    }

    /**
     * 输出字段校验结果。
     *
     * @param exception 字段校验异常
     * @return 参数错误响应
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Object>> validation(MethodArgumentNotValidException exception) {
        var errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage()).toList();
        return ResponseEntity.badRequest().body(new ApiResponse<>(400, "请检查填写内容", errors));
    }

    /**
     * 处理协议和查询参数错误。
     *
     * @param exception 请求异常
     * @return 参数错误响应
     */
    @ExceptionHandler({HttpMessageNotReadableException.class, HandlerMethodValidationException.class,
            MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiResponse<Object>> malformed(Exception exception) {
        return ResponseEntity.badRequest().body(new ApiResponse<>(400, "请求格式或参数不正确", null));
    }

    /**
     * 转换数据库约束冲突。
     *
     * @param exception 数据库约束异常
     * @return 冲突响应
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Object>> conflict(DataIntegrityViolationException exception) {
        log.warn("数据库约束冲突", exception);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiResponse<>(409, "数据已存在或关联状态发生变化", null));
    }

    /**
     * 记录未预期异常，避免向页面暴露内部信息。
     *
     * @param exception 未预期异常
     * @return 服务错误响应
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> unexpected(Exception exception) {
        if (exception instanceof ErrorResponse error) {
            int status = error.getStatusCode().value();
            return ResponseEntity.status(error.getStatusCode()).headers(error.getHeaders())
                    .body(new ApiResponse<>(status, "请求路径或方法不可用", null));
        }
        log.error("请求处理失败", exception);
        return ResponseEntity.internalServerError().body(new ApiResponse<>(500, "操作失败，请稍后重试", null));
    }
}
