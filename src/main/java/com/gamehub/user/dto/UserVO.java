/*
 * 用户视图对象 UserVO
 * 职责：对外暴露的用户信息（ID、用户名、创建时间），不含密码哈希。
 */
package com.gamehub.user.dto;

import com.gamehub.user.entity.User;
import java.time.LocalDateTime;

public record UserVO(Long id, String username, LocalDateTime createdAt) {

    public static UserVO from(User user) {
        return new UserVO(user.getId(), user.getUsername(), user.getCreatedAt());
    }
}
