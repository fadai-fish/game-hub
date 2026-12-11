/*
 * JWT 配置 JwtProperties
 * 职责：绑定 app.jwt.* 配置，包括 HS256 密钥（JWT_SECRET 环境变量）与 Access Token 有效期。
 */
package com.gamehub.common.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 配置：密钥来自环境变量 JWT_SECRET（HS256 要求至少 32 字节），有效期默认 2 小时。
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, Duration accessTokenTtl) {
}
