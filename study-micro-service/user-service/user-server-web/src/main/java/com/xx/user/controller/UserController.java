package com.xx.user.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.xx.micro.common.result.Result;
import com.xx.user.api.response.UserResponse;
import com.xx.user.dto.UserRegisterRequest;
import com.xx.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Random;
import java.util.RandomAccess;

/**
 * 用户控制器
 * <p>
 * 提供用户相关的 HTTP 接口
 * </p>
 */
@Slf4j
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 用户注册接口
     * <p>
     * POST /api/user/register
     * </p>
     *
     * @param request 注册请求参数（使用@Valid 进行校验）
     * @return 注册结果
     */
    @PostMapping("/register")
    public Result<UserResponse> register(@Valid @RequestBody UserRegisterRequest request) {
        log.info("接收到注册请求：{}", request.getUsername());
        UserResponse response = userService.register(request);
        return Result.success("注册成功", response);
    }

    /**
     * 根据 ID 查询用户接口
     * <p>
     * GET /api/user/{id}
     * </p>
     *
     * @param id 用户 ID
     * @return 用户信息
     */
    @GetMapping("/{id}")
    @SentinelResource(value = "getUserById")
    public Result<UserResponse> getUserById(@PathVariable Long id) throws InterruptedException {
        log.debug("查询用户：{}", id);
        UserResponse response = userService.getUserById(id);
        //Thread.sleep(100); // 模拟随机延迟，增加不确定性
        int a = 1/0;
        return Result.success(response);
    }

    public Result<UserResponse> getUserByIdFallback(Long id, Throwable ex) {
        log.error("查询用户失败，进入降级逻辑：id={}, error={}", id, ex.getMessage());
        UserResponse fallbackResponse = new UserResponse();
        fallbackResponse.setId(id);
        fallbackResponse.setUsername("熔断用户");
        return Result.success("服务降级返回", fallbackResponse);
    }

    public Result<UserResponse> getUserByIdBlockHandler(Long id, Throwable ex) {
        log.error("查询用户失败，进入限流逻辑：id={}, error={}", id, ex.getMessage());
        UserResponse fallbackResponse = new UserResponse();
        fallbackResponse.setId(id);
        fallbackResponse.setUsername("限流用户");
        return Result.success("服务限流返回", fallbackResponse);
    }

    /**
     * 扣减用户余额接口
     * <p>
     * POST /api/user/deduct-balance
     * </p>
     *
     * @param userId 用户 ID
     * @param amount 扣减金额
     * @return 扣减结果
     */
    @PostMapping("/deduct-balance")
    public Result<Void> deductBalance(@RequestParam Long userId, @RequestParam java.math.BigDecimal amount) {
        log.info("扣减用户余额：userId={}, amount={}", userId, amount);
        userService.deductBalance(userId, amount);
        return Result.success("扣减成功", null);
    }

    /**
     * 健康检查接口
     * <p>
     * GET /api/user/health
     * </p>
     *
     * @return 健康状态
     */
    @GetMapping("/health")
    public Result<String> health() {
        return Result.success("user-service is running");
    }
}
