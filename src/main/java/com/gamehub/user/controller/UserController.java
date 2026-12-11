/*
 * 当前用户接口 UserController
 * 职责：GET /api/me 返回令牌对应用户的信息，身份只来自认证上下文。
 */
package com.gamehub.user.controller;

import com.gamehub.common.api.R;
import com.gamehub.common.security.AuthFilter;
import com.gamehub.common.security.AuthUser;
import com.gamehub.user.dto.UserVO;
import com.gamehub.user.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * 当前用户信息：身份只来自令牌，忽略客户端可能传入的任何用户标识。
     */
    @GetMapping
    public R<UserVO> me(@RequestAttribute(AuthFilter.ATTR_USER) AuthUser currentUser) {
        return R.ok(UserVO.from(userService.getById(currentUser.id())));
    }
}
