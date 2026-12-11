/*
 * 密码编码器配置 PasswordEncoderConfig
 * 职责：注册 BCryptPasswordEncoder Bean，用于密码哈希与校验（不引入完整 Spring Security）。
 */
package com.gamehub.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class PasswordEncoderConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
