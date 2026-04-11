package com.xx.rpc.server.service;

import com.xx.rpc.api.User;
import com.xx.rpc.api.UserService;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class UserServiceImpl implements UserService {
    @Override
    public User getUserById(Integer userId) {
        log.debug("查询用户：{}", userId);
        return User.builder().id(userId).name("xx").phone("123456").build();
    }
}
