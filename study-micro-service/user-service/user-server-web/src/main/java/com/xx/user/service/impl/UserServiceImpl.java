package com.xx.user.service.impl;

import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xx.micro.common.exception.BusinessException;
import com.xx.user.api.response.UserResponse;
import com.xx.user.dto.UserRegisterRequest;
import com.xx.user.entity.User;
import com.xx.user.mapper.UserMapper;
import com.xx.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * 用户服务实现类
 * <p>
 * 实现用户注册、查询等业务逻辑
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    /**
     * 用户注册
     * <p>
     * 1. 检查用户名是否已存在
     * 2. 密码加密
     * 3. 保存用户到数据库
     * </p>
     *
     * @param request 注册请求参数
     * @return 注册成功的用户信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserResponse register(UserRegisterRequest request) {
        log.info("开始注册用户：{}", request.getUsername());

        // 1. 检查用户名是否已存在
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, request.getUsername());
        User existUser = this.getOne(queryWrapper);

        if (existUser != null) {
            log.warn("用户名已存在：{}", request.getUsername());
            throw new BusinessException("用户名已存在");
        }

        // 2. 创建用户对象
        User user = new User();
        BeanUtils.copyProperties(request, user);

        // 3. 密码加密（使用 MD5）
        user.setPassword(SecureUtil.md5(request.getPassword()));

        // 4. 设置默认状态为正常
        user.setStatus(1);

        // 5. 保存用户
        this.save(user);
        log.info("用户注册成功，ID: {}", user.getId());

        // 6. 返回响应（不返回密码）
        return convertToResponse(user);
    }

    /**
     * 根据 ID 查询用户
     *
     * @param id 用户 ID
     * @return 用户信息
     */
    @Override
    public UserResponse getUserById(Long id) {
        log.debug("根据 ID 查询用户：{}", id);

        User user = this.getById(id);
        if (user == null) {
            log.warn("用户不存在，ID: {}", id);
            throw new BusinessException("用户不存在");
        }

        return convertToResponse(user);
    }

    /**
     * 扣减用户余额（分布式事务由订单服务的 @GlobalTransactional 管理）
     *
     * @param userId 用户 ID
     * @param amount 扣减金额
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deductBalance(Long userId, BigDecimal amount) {
        log.info("开始扣减用户余额：userId={}, amount={}", userId, amount);
        
        // 1. 查询用户
        User user = this.getById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        
        // 2. 检查余额是否充足
        if (user.getBalance().compareTo(amount) < 0) {
            throw new BusinessException("用户余额不足");
        }
        
        // 3. 扣减余额
        user.setBalance(user.getBalance().subtract(amount));
        
        // 4. 更新用户
        boolean updated = this.updateById(user);
        if (!updated) {
            throw new BusinessException("扣减余额失败");
        }
        
        log.info("扣减余额成功：userId={}, 新余额={}", userId, user.getBalance());
    }

    /**
     * 根据用户名查询用户
     *
     * @param username 用户名
     * @return 用户实体
     */
    @Override
    public User getUserByUsername(String username) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, username);
        return this.getOne(queryWrapper);
    }

    /**
     * 将 User 实体转换为 UserResponse
     *
     * @param user 用户实体
     * @return 用户响应 DTO
     */
    private UserResponse convertToResponse(User user) {
        UserResponse response = new UserResponse();
        BeanUtils.copyProperties(user, response);
        return response;
    }
}
