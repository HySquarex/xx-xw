package com.study.esnotes.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.study.esnotes.auth.AuthService;
import com.study.esnotes.common.ApiResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfException;

@Configuration
public class SecurityConfig {
    private static final int CSRF_INVALID = 40301;

    /**
     * 配置账号密码哈希。
     *
     * @return 密码编码器
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 配置同源会话登录、角色和请求防伪。
     *
     * @param http 安全配置器
     * @param json JSON 序列化器
     * @param users 用户服务
     * @return 安全过滤器链
     * @throws Exception 配置失败
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper json, AuthService users) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/index.html", "/assets/**", "/api/auth/csrf", "/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/notes", "/api/notes/*", "/api/notes/*/comments", "/api/comments/*/replies",
                        "/api/notes/*/related", "/api/notes/*/comments/search", "/api/notes/*/comments/*/location").permitAll()
                .requestMatchers("/api/search/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated());
        http.formLogin(form -> form.loginProcessingUrl("/api/auth/login")
                .successHandler((request, response, authentication) -> {
                    response.setContentType("application/json;charset=UTF-8");
                    json.writeValue(response.getOutputStream(), ApiResponse.ok(users.current(authentication)));
                })
                .failureHandler((request, response, exception) -> {
                    response.setStatus(401);
                    response.setContentType("application/json;charset=UTF-8");
                    json.writeValue(response.getOutputStream(), new ApiResponse<>(401, "账号或密码不正确", null));
                }));
        http.logout(logout -> logout.logoutUrl("/api/auth/logout").logoutSuccessHandler((request, response, authentication) -> {
            response.setContentType("application/json;charset=UTF-8");
            json.writeValue(response.getOutputStream(), ApiResponse.ok(null));
        }));
        http.exceptionHandling(errors -> errors
                .authenticationEntryPoint((request, response, exception) -> {
                    response.setStatus(401);
                    response.setContentType("application/json;charset=UTF-8");
                    json.writeValue(response.getOutputStream(), new ApiResponse<>(401, "请先登录", null));
                })
                .accessDeniedHandler((request, response, exception) -> {
                    response.setStatus(403);
                    response.setContentType("application/json;charset=UTF-8");
                    if (exception instanceof CsrfException) {
                        json.writeValue(response.getOutputStream(), new ApiResponse<>(CSRF_INVALID, "请求令牌已失效，请重试", null));
                        return;
                    }
                    json.writeValue(response.getOutputStream(), new ApiResponse<>(403, "没有权限", null));
                }));
        return http.build();
    }
}
