package com.study.esnotes.auth;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AuthService implements UserDetailsService {
    private final JdbcClient jdbc;

    /**
     * 创建账号服务。
     *
     * @param jdbc 数据库客户端
     */
    public AuthService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 为框架加载登录凭据。
     *
     * @param username 登录名
     * @return 用户凭据和角色
     * @throws UsernameNotFoundException 账号不存在
     */
    @Override
    public UserDetails loadUserByUsername(String username) {
        return jdbc.sql("SELECT username, password_hash, role FROM app_user WHERE username = :username")
                .param("username", username).query((rs, row) -> User.withUsername(rs.getString("username"))
                        .password(rs.getString("password_hash")).roles(rs.getString("role")).build())
                .optional().orElseThrow(() -> new UsernameNotFoundException("账号不存在"));
    }

    /**
     * 读取登录用户的业务身份。
     *
     * @param authentication 当前认证信息
     * @return 用户资料，不包含密码
     */
    public CurrentUser current(Authentication authentication) {
        return jdbc.sql("SELECT id, username, nickname, role FROM app_user WHERE username = :username")
                .param("username", authentication.getName()).query(CurrentUser.class).single();
    }
}
