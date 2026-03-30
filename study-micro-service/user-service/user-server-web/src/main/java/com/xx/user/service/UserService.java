package com.xx.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xx.user.api.response.UserResponse;
import com.xx.user.dto.UserRegisterRequest;
import com.xx.user.entity.User;

/**
 * 用户服务接口
 * <p>
 * 定义用户相关的业务操作方法
 * </p>
 */
public interface UserService extends IService<User> {

    /**
     * 用户注册
     *
     * @param request 注册请求参数
     * @return 注册成功的用户信息
     * @throws RuntimeException 注册失败时抛出
     */
    UserResponse register(UserRegisterRequest request);

    /**
     * 根据 ID 查询用户
     *
     * @param id 用户 ID
     * @return 用户信息
     */
    UserResponse getUserById(Long id);

    /**
     * 扣减用户余额
     *
     * @param userId 用户 ID
     * @param amount 扣减金额
     */
    void deductBalance(Long userId, java.math.BigDecimal amount);

    /**
     * 根据用户名查询用户
     *
     * @param username 用户名
     * @return 用户信息
     */
    User getUserByUsername(String username);
}
