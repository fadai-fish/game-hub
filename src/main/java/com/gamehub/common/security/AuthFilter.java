/*
 * 统一认证 Filter AuthFilter
 * 职责：拦截 /api/** 请求，校验 Authorization: Bearer 令牌（格式、签名、有效期），
 * 成功后把 AuthUser 写入请求属性；注册、登录及只读目录接口为公开路径直接放行。
 */
package com.gamehub.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gamehub.common.api.R;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 统一认证 Filter：校验 Authorization: Bearer 令牌，成功后把当前用户放入请求属性。
 * 公开路径：注册、登录，以及只读的目录浏览接口。
 */
@Component
public class AuthFilter extends OncePerRequestFilter {

    public static final String ATTR_USER = "gamehub.auth.user";

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;

    public AuthFilter(JwtService jwtService, ObjectMapper objectMapper) {
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (!path.startsWith("/api/")) {
            return true;
        }
        if ("GET".equals(request.getMethod())
                && (path.equals("/api/games")
                || path.startsWith("/api/games/")
                || path.equals("/api/tags"))) {
            return true;
        }
        return path.equals("/api/auth/register") || path.equals("/api/auth/login");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null
                || !header.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            writeUnauthorized(response, "缺少访问令牌");
            return;
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            writeUnauthorized(response, "访问令牌为空");
            return;
        }

        try {
            request.setAttribute(ATTR_USER, jwtService.authenticate(token));
        } catch (ExpiredJwtException e) {
            writeUnauthorized(response, "访问令牌已过期");
            return;
        } catch (JwtException | IllegalArgumentException e) {
            writeUnauthorized(response, "访问令牌无效");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), R.error(40101, message));
    }
}
