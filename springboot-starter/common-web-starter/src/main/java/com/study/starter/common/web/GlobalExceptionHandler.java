package com.study.starter.common.web;

import com.study.starter.common.web.base.R;
import com.study.starter.common.web.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * @author hanyangyang
 * @since 2026/1/1
 **/
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public R businessExceptionHandler(BusinessException e){
      log.error("发生业务异常,msg:{}",e.getMessage(),e);
      return R.fail(e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public R execptionHandler(Exception e){
        log.error("发生未知异常，msg:{}",e.getMessage());
        return R.fail(e.getMessage());
    }

}
