/*
 * 认证接口 AuthController
 * 职责：注册、登录、退出登录；注册/登录成功后签发 JWT Access Token。
 */
package com.gamehub.user.controller;

import com.gamehub.common.api.R;
import com.gamehub.common.security.JwtService;
import com.gamehub.user.dto.AuthResponse;
import com.gamehub.user.dto.LoginRequest;
import com.gamehub.user.dto.RegisterRequest;
import com.gamehub.user.dto.UserVO;
import com.gamehub.user.entity.User;
import com.gamehub.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    //保证依赖不可变
    private final UserService userService;//final,声明不赋值，就必须在构造函数赋值，保证引用不可变
    private final JwtService jwtService;

    public AuthController(UserService userService, JwtService jwtService) {
        this.userService = userService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public R<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return R.ok(issueToken(userService.register(request.username(), request.password())));
    }

    @PostMapping("/login")
    public R<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return R.ok(issueToken(userService.login(request.username(), request.password())));
    }

    /**
     * 无状态退出：初版不维护服务端令牌黑名单，客户端丢弃令牌即为退出；
     * 令牌在过期前仍可被验证通过（已明确的取舍）。
     */
    @PostMapping("/logout")
    public R<Void> logout() {
        return R.ok();
    }

    private AuthResponse issueToken(User user) {
        JwtService.IssuedToken issued = jwtService.issue(user.getId(), user.getUsername());
        return new AuthResponse(issued.token(), "Bearer", issued.expiresAt(), UserVO.from(user));
    }
}
