/*
 * 请求追踪验收测试 RequestIdFilterTests
 * 职责：验证 X-Request-Id 的生成、客户端 ID 透传与非法值替换，
 * 以及 401 等错误响应同样携带追踪 ID。
 */
package com.gamehub;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RequestIdFilterTests {

    @Autowired
    private TestRestTemplate rest;

    @Test
    void generatesUuidRequestIdForApiResponses() {
        ResponseEntity<String> response = rest.getForEntity("/api/games", String.class);

        String requestId = response.getHeaders().getFirst("X-Request-Id");
        assertThat(requestId).isNotBlank();
        assertThat(UUID.fromString(requestId)).isNotNull();
    }

    @Test
    void echoesClientSuppliedRequestId() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Request-Id", "client-trace-0001");
        ResponseEntity<String> response = rest.exchange(
                "/api/games", HttpMethod.GET, new HttpEntity<>(headers), String.class);

        assertThat(response.getHeaders().getFirst("X-Request-Id")).isEqualTo("client-trace-0001");
    }

    @Test
    void replacesMalformedClientRequestId() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Request-Id", "bad id with spaces");
        ResponseEntity<String> response = rest.exchange(
                "/api/games", HttpMethod.GET, new HttpEntity<>(headers), String.class);

        String requestId = response.getHeaders().getFirst("X-Request-Id");
        assertThat(requestId).isNotEqualTo("bad id with spaces");
        assertThat(UUID.fromString(requestId)).isNotNull();
    }

    @Test
    void errorResponsesAlsoCarryRequestId() {
        ResponseEntity<String> response = rest.getForEntity("/api/me", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getHeaders().getFirst("X-Request-Id")).isNotBlank();
    }

    @Test
    void generatesDistinctIdsPerRequest() {
        String first = rest.getForEntity("/api/games", String.class)
                .getHeaders().getFirst("X-Request-Id");
        String second = rest.getForEntity("/api/games", String.class)
                .getHeaders().getFirst("X-Request-Id");

        assertThat(first).isNotEqualTo(second);
    }
}
