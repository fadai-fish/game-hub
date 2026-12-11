/*
 * 业务异常 BusinessException
 * 职责：携带业务错误码与 HTTP 状态，由全局异常处理器统一转换为标准响应。
 */
package com.gamehub.common.exception;

import org.springframework.http.HttpStatus;

public class BusinessException extends RuntimeException {

    private final int code;
    private final HttpStatus status;

    public BusinessException(int code, String message, HttpStatus status) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public int getCode() {
        return code;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
