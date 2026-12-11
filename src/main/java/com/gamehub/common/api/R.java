/*
 * 统一响应结构 R<T>
 * 职责：所有 REST 接口的返回包装；code = 0 表示成功，非 0 为业务错误码，附带 message 与数据体。
 */
package com.gamehub.common.api;

/**
 * 统一响应结构：code = 0 表示成功，非 0 为业务错误码。
 */
public record R<T>(int code, String message, T data) {

    public static <T> R<T> ok(T data) {
        return new R<>(0, "OK", data);
    }

    public static R<Void> ok() {
        return new R<>(0, "OK", null);
    }

    public static <T> R<T> error(int code, String message) {
        return new R<>(code, message, null);
    }
}
