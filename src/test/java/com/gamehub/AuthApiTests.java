/*
 * 认证接口验收测试 AuthApiTests
 * 职责：覆盖注册/登录/退出/当前用户、JWT 签名与有效期校验、BCrypt 密码哈希、
 * 归属校验（客户端用户标识被忽略）及公开路径访问。
 */
package com.gamehub;

import com.gamehub.common.security.JwtProperties;
import com.gamehub.common.security.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 第一阶段认证验收：
 * 注册/登录/退出/当前用户、JWT 签名与有效期校验、密码哈希、归属校验、公开路径。
 * 测试用户统一使用 itx 前缀，结束后清理。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthApiTests {

    record ApiResponse<T>(int code, String message, T data) {
    }

    record AuthPayload(String accessToken, String tokenType, String expiresAt, UserPayload user) {
    }

    record UserPayload(Long id, String username, String createdAt) {
    }

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private JwtProperties jwtProperties;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM users WHERE username LIKE 'itx%'");
    }

    private String newUsername() {
        return "itx" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    private ApiResponse<AuthPayload> register(String username, String password) {
        ResponseEntity<ApiResponse<AuthPayload>> response = rest.exchange(
                "/api/auth/register",
                HttpMethod.POST,
                new HttpEntity<>(Map.of("username", username, "password", password)),
                new ParameterizedTypeReference<>() {
                });
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private ApiResponse<AuthPayload> login(String username, String password) {
        ResponseEntity<ApiResponse<AuthPayload>> response = rest.exchange(
                "/api/auth/login",
                HttpMethod.POST,
                new HttpEntity<>(Map.of("username", username, "password", password)),
                new ParameterizedTypeReference<>() {
                });
        return response.getBody();
    }

    private ResponseEntity<ApiResponse<UserPayload>> me(String token, String query) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return rest.exchange(
                "/api/me" + (query == null ? "" : query),
                HttpMethod.GET,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<>() {
                });
    }

    @Test
    void registerReturnsTokenAndStoresBcryptHash() {
        String username = newUsername();

        ApiResponse<AuthPayload> response = register(username, "Password123");

        assertThat(response.code()).isZero();
        assertThat(response.data().accessToken()).isNotBlank();
        assertThat(response.data().tokenType()).isEqualTo("Bearer");
        assertThat(response.data().user().username()).isEqualTo(username);

        String hash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM users WHERE username = ?", String.class, username);
        assertThat(hash).startsWith("$2");
        assertThat(hash).doesNotContain("Password123");
    }

    @Test
    void loginWithCorrectPasswordReturnsWorkingToken() {
        String username = newUsername();
        register(username, "Password123");

        ApiResponse<AuthPayload> response = login(username, "Password123");

        assertThat(response.code()).isZero();
        ResponseEntity<ApiResponse<UserPayload>> me = me(response.data().accessToken(), null);
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(me.getBody().data().username()).isEqualTo(username);
    }

    @Test
    void loginWithWrongPasswordIsRejected() {
        String username = newUsername();
        register(username, "Password123");

        ResponseEntity<ApiResponse<AuthPayload>> response = rest.exchange(
                "/api/auth/login",
                HttpMethod.POST,
                new HttpEntity<>(Map.of("username", username, "password", "WrongPassword1")),
                new ParameterizedTypeReference<>() {
                });

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().message()).isEqualTo("用户名或密码错误");
    }

    @Test
    void duplicateRegistrationConflicts() {
        String username = newUsername();
        register(username, "Password123");

        ResponseEntity<ApiResponse<AuthPayload>> response = rest.exchange(
                "/api/auth/register",
                HttpMethod.POST,
                new HttpEntity<>(Map.of("username", username, "password", "Password123")),
                new ParameterizedTypeReference<>() {
                });

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().code()).isEqualTo(40901);
    }

    @Test
    void shortPasswordIsRejectedByValidation() {
        ResponseEntity<ApiResponse<AuthPayload>> response = rest.exchange(
                "/api/auth/register",
                HttpMethod.POST,
                new HttpEntity<>(Map.of("username", newUsername(), "password", "short")),
                new ParameterizedTypeReference<>() {
                });

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo(40001);
    }

    @Test
    void meWithoutTokenIsRejected() {
        ResponseEntity<ApiResponse<UserPayload>> response = me(null, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().code()).isEqualTo(40101);
    }

    @Test
    void meWithTamperedTokenIsRejected() {
        String username = newUsername();
        String token = register(username, "Password123").data().accessToken();

        String[] parts = token.split("\\.");
        char[] payload = parts[1].toCharArray();
        payload[payload.length - 1] = payload[payload.length - 1] == 'A' ? 'B' : 'A';
        String tampered = parts[0] + "." + new String(payload) + "." + parts[2];

        ResponseEntity<ApiResponse<UserPayload>> response = me(tampered, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().message()).isEqualTo("访问令牌无效");
    }

    @Test
    void meWithTokenSignedByAnotherKeyIsRejected() {
        JwtService foreign = new JwtService(new JwtProperties(
                "another-dev-secret-key-another-dev-secret-key-0123456789", Duration.ofHours(1)));

        ResponseEntity<ApiResponse<UserPayload>> response =
                me(foreign.issue(1L, "itxforeign").token(), null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void meWithExpiredTokenIsRejected() {
        JwtService expired = new JwtService(
                new JwtProperties(jwtProperties.secret(), Duration.ofSeconds(-60)));

        ResponseEntity<ApiResponse<UserPayload>> response =
                me(expired.issue(1L, "itxexpired").token(), null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().message()).isEqualTo("访问令牌已过期");
    }

    @Test
    void meIgnoresClientSuppliedUserId() {
        String username = newUsername();
        ApiResponse<AuthPayload> registered = register(username, "Password123");

        ResponseEntity<ApiResponse<UserPayload>> response =
                me(registered.data().accessToken(), "?userId=999999");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().data().id()).isEqualTo(registered.data().user().id());
        assertThat(response.getBody().data().username()).isEqualTo(username);
    }

    @Test
    void logoutRequiresTokenAndTokenStaysValidUntilExpiry() {
        String username = newUsername();
        String token = register(username, "Password123").data().accessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        ResponseEntity<ApiResponse<Void>> logout = rest.exchange(
                "/api/auth/logout",
                HttpMethod.POST,
                new HttpEntity<>(headers),
                new ParameterizedTypeReference<>() {
                });
        assertThat(logout.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<ApiResponse<Void>> anonymousLogout = rest.exchange(
                "/api/auth/logout",
                HttpMethod.POST,
                new HttpEntity<>(new HttpHeaders()),
                new ParameterizedTypeReference<>() {
                });
        assertThat(anonymousLogout.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        // 无状态退出：初版不维护黑名单，令牌在过期前仍可验证（已记录为接受的取舍）
        assertThat(me(token, null).getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
