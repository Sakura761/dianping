package com.sakura.hmdp.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.sakura.hmdp.exception.BusinessException;

/**
 * Centralized exception handling for REST controllers.
 * 仅处理 /api/** 路径下的异常，避免干扰 Swagger/OpenAPI 文档生成。
 */
@Slf4j
@RestControllerAdvice(basePackages = "com.sakura.hmdp.controller")
public class GlobalExceptionHandler {

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Result<Void> handleValidationException(Exception ex) {
        ObjectError error = null;
        if (ex instanceof MethodArgumentNotValidException manve) {
            error = manve.getBindingResult().getFieldError();
        } else if (ex instanceof BindException bindException) {
            error = bindException.getBindingResult().getFieldError();
        }
        String message = error != null ? error.getDefaultMessage() : "参数校验失败";
        log.warn("Validation failed: {}", message);
        return Result.fail(400, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<Void> handleBodyParseException(HttpMessageNotReadableException ex) {
        log.warn("Request body parse error", ex);
        return Result.fail(400, "请求数据格式错误");
    }

    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException ex) {
        if (ex.getStatusCode() >= 500) {
            log.error("Business exception: {}", ex.getMessage(), ex);
        } else {
            log.warn("Business exception: {}", ex.getMessage());
        }
        return Result.fail(ex.getStatusCode(), ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Result<Void> handleIllegalArgumentException(IllegalArgumentException ex) {
        log.warn("Business validation error: {}", ex.getMessage());
        return Result.fail(400, ex.getMessage());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Result<Void> handleNoResourceFoundException(NoResourceFoundException ex) {
        // 静态资源（如 favicon.ico）未找到，仅记录 DEBUG 级别日志
        log.debug("Static resource not found: {}", ex.getResourcePath());
        return Result.fail(404, "资源不存在");
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleUnexpectedException(Exception ex) {
        log.error("Unexpected server error", ex);
        return Result.fail(500, "服务器开小差了，请稍后再试");
    }
}
