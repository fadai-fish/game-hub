/*
 * 当前认证用户 AuthUser
 * 职责：JWT 校验通过后放入请求上下文的身份对象（用户 ID + 用户名）。
 */
package com.gamehub.common.security;

/**
 * 认证后的当前用户，由统一认证 Filter 从 JWT 解析后放入请求上下文。
 */
public record AuthUser(Long id, String username) {
}
