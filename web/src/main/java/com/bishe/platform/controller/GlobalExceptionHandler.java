package com.bishe.platform.controller;

import com.bishe.platform.common.ApiResponse;
import com.bishe.platform.common.BadRequestException;
import com.bishe.platform.common.ConcurrentModificationException;
import com.bishe.platform.common.ForbiddenException;
import com.bishe.platform.common.NotFoundException;
import com.bishe.platform.common.OptimisticLockException;
import com.bishe.platform.common.RequestContext;
import com.bishe.platform.common.UnauthorizedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleValidation(MethodArgumentNotValidException exception) {
        String requestId = requestId();
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("参数错误");
        log.warn("validation failed requestId={} message={}", requestId, message);
        return ApiResponse.fail(message, requestId);
    }

    @ExceptionHandler(BadRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleBadRequest(BadRequestException exception) {
        String requestId = requestId();
        log.warn("bad request requestId={} message={}", requestId, exception.getMessage());
        return ApiResponse.fail(exception.getMessage(), requestId);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleIllegalArgument(IllegalArgumentException exception) {
        String requestId = requestId();
        log.warn("business rejected requestId={} message={}", requestId, exception.getMessage());
        return ApiResponse.fail(exception.getMessage(), requestId);
    }

    @ExceptionHandler(UnauthorizedException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ApiResponse<Void> handleUnauthorized(UnauthorizedException exception) {
        String requestId = requestId();
        log.warn("unauthorized requestId={} message={}", requestId, exception.getMessage());
        return ApiResponse.fail(exception.getMessage(), requestId);
    }

    @ExceptionHandler(ForbiddenException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ApiResponse<Void> handleForbidden(ForbiddenException exception) {
        String requestId = requestId();
        log.warn("forbidden requestId={} message={}", requestId, exception.getMessage());
        return ApiResponse.fail(exception.getMessage(), requestId);
    }

    @ExceptionHandler(OptimisticLockException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiResponse<Void> handleOptimisticLock(OptimisticLockException exception) {
        String requestId = requestId();
        log.warn("optimistic lock conflict requestId={} message={}", requestId, exception.getMessage());
        return ApiResponse.fail(exception.getMessage(), requestId);
    }

    @ExceptionHandler(ConcurrentModificationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiResponse<Void> handleConcurrentModification(ConcurrentModificationException exception) {
        String requestId = requestId();
        log.warn("concurrent modification conflict requestId={} resource={}[{}] expectedVersion={}",
            requestId, exception.getResourceType(), exception.getResourceId(), exception.getExpectedVersion());
        return ApiResponse.fail(exception.getMessage(), requestId);
    }

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiResponse<Void> handleNotFound(NotFoundException exception) {
        String requestId = requestId();
        log.warn("not found requestId={} message={}", requestId, exception.getMessage());
        return ApiResponse.fail(exception.getMessage(), requestId);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleUnreadableMessage(HttpMessageNotReadableException exception) {
        String requestId = requestId();
        log.warn("request body unreadable requestId={} message={}", requestId, exception.getMessage());
        return ApiResponse.fail("请求参数格式错误，请检查金额、枚举和 JSON 格式", requestId);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResponse<Void> handleException(Exception exception) {
        String requestId = requestId();
        log.error("unhandled exception requestId={}", requestId, exception);
        return ApiResponse.fail("系统繁忙，请稍后重试。请求编号：" + requestId, requestId);
    }

    private String requestId() {
        return RequestContext.currentRequestId();
    }
}
