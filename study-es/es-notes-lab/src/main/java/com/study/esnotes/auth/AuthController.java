package com.study.esnotes.auth;

import com.study.esnotes.common.ApiResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService users;

    /**
     * 创建登录资料接口。
     *
     * @param users 账号服务
     */
    public AuthController(AuthService users) {
        this.users = users;
    }

    /**
     * 获取请求防伪令牌。
     *
     * @param token 当前会话令牌
     * @return 请求头名和令牌
     */
    @GetMapping("/csrf")
    public ApiResponse<Token> csrf(CsrfToken token) {
        return ApiResponse.ok(new Token(token.getHeaderName(), token.getToken()));
    }

    /**
     * 查询当前登录身份。
     *
     * @param authentication 当前认证信息
     * @return 用户资料
     */
    @GetMapping("/me")
    public ApiResponse<CurrentUser> me(Authentication authentication) {
        return ApiResponse.ok(users.current(authentication));
    }

    public record Token(String headerName, String token) {
    }
}
