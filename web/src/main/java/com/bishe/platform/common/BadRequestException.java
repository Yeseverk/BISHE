package com.bishe.platform.common;

/**
 * 错误请求异常（HTTP 400）
 * 用于业务验证失败、参数不合法等场景
 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }

    public BadRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}
