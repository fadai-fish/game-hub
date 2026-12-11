/*
 * 静态页面冒烟测试 StaticPagesTests
 * 职责：验证首页、登录页、详情页可正常访问，且带有 CSP 与令牌存储所需的前端脚本。
 */
package com.gamehub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StaticPagesTests {

    @Autowired
    private TestRestTemplate rest;

    @Test
    void indexPageIsServed() {
        ResponseEntity<String> response = rest.getForEntity("/", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("GameHub").contains("js/index.js")
                .contains("Content-Security-Policy");
    }

    @Test
    void loginPageIsServed() {
        ResponseEntity<String> response = rest.getForEntity("/login.html", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("js/login.js").contains("Content-Security-Policy");
    }

    @Test
    void detailPageIsServed() {
        ResponseEntity<String> response = rest.getForEntity("/detail.html?id=1", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("js/detail.js").contains("Content-Security-Policy");
    }

    @Test
    void sharedScriptAndStylesAreServed() {
        ResponseEntity<String> script = rest.getForEntity("/js/app.js", String.class);
        ResponseEntity<String> style = rest.getForEntity("/css/style.css", String.class);

        assertThat(script.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(script.getBody()).contains("sessionStorage").contains("Authorization");
        assertThat(style.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
