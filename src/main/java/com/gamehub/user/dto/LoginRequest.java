/*
 * 登录请求体 LoginRequest
 * 职责：接收用户名与密码，进行非空校验。
 */
package com.gamehub.user.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "用户名不能为空") String username,
        @NotBlank(message = "密码不能为空") String password) {
}
