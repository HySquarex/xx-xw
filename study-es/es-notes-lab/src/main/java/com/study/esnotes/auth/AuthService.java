package com.study.esnotes.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.study.esnotes.mapper.AppUserMapper;
import com.study.esnotes.pojo.entity.AppUserEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AuthService implements UserDetailsService {
    private final AppUserMapper mapper;

    /**
     * 创建账号服务。
     *
     * @param mapper 账号数据访问
     */
    public AuthService(AppUserMapper mapper) {
        this.mapper = mapper;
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
        AppUserEntity account = mapper.selectOne(Wrappers.<AppUserEntity>lambdaQuery()
                .eq(AppUserEntity::getUsername, username));
        if (account == null) {
            throw new UsernameNotFoundException("账号不存在");
        }
        return User.withUsername(account.getUsername()).password(account.getPasswordHash())
                .roles(account.getRole()).build();
    }

    /**
     * 读取登录用户的业务身份。
     *
     * @param authentication 当前认证信息
     * @return 用户资料，不包含密码
     */
    public CurrentUser current(Authentication authentication) {
        AppUserEntity account = mapper.selectOne(Wrappers.<AppUserEntity>lambdaQuery()
                .eq(AppUserEntity::getUsername, authentication.getName()));
        if (account == null) {
            throw new UsernameNotFoundException("账号不存在");
        }
        return new CurrentUser(account.getId(), account.getUsername(), account.getNickname(), account.getRole());
    }
}
