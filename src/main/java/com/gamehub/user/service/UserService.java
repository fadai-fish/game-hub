/*
 * 用户服务 UserService
 * 职责：注册（BCrypt 哈希、重名校验）、登录（BCrypt 密码校验）、按 ID 查询用户。
 */
package com.gamehub.user.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gamehub.common.exception.BusinessException;
import com.gamehub.user.entity.User;
import com.gamehub.user.mapper.UserMapper;
import java.time.LocalDateTime;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(String username, String rawPassword) {
        String name = username.trim();
        if (userMapper.selectCount(Wrappers.<User>lambdaQuery().eq(User::getUsername, name)) > 0) {
            throw new BusinessException(40901, "用户名已存在", HttpStatus.CONFLICT);
        }

        User user = new User();
        user.setUsername(name);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setCreatedAt(LocalDateTime.now());
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            // 并发注册同名用户时由唯一索引兜底
            throw new BusinessException(40901, "用户名已存在", HttpStatus.CONFLICT);
        }
        return user;
    }

    public User login(String username, String rawPassword) {
        User user = userMapper.selectOne(
                Wrappers.<User>lambdaQuery().eq(User::getUsername, username.trim()));
        if (user == null || !passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new BusinessException(40102, "用户名或密码错误", HttpStatus.UNAUTHORIZED);
        }
        return user;
    }

    public User getById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(40103, "用户不存在", HttpStatus.UNAUTHORIZED);
        }
        return user;
    }
}
