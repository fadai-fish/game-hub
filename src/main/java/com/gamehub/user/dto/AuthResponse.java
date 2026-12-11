/*
 * 认证响应 AuthResponse
 * 职责：注册/登录成功后返回 Access Token、令牌类型、过期时间与用户信息。
 */
package com.gamehub.user.dto;

import java.time.Instant;

public record AuthResponse(
        String accessToken,
        String tokenType,
        Instant expiresAt,
        UserVO user) {
}
