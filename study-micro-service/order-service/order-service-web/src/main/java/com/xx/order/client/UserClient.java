package com.xx.order.client;

import com.xx.micro.common.result.Result;
import com.xx.order.config.FeignConfig;
import com.xx.user.api.response.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 用户服务 Feign 客户端
 * <p>
 * 用于订单服务调用用户服务接口
 * </p>
 *
 * @FeignClient: 声明这是一个 Feign 客户端
 * - name: 指定远程服务名称
 * - fallbackFactory: 指定降级工厂类（服务不可用时执行）
 */
@FeignClient(name = "user-service", fallbackFactory = UserClientFallbackFactory.class, configuration = FeignConfig.class)
public interface UserClient {

    /**
     * 根据 ID 查询用户信息
     *
     * @param id 用户 ID
     * @return 用户信息
     */
    @GetMapping("/api/user/{id}")
    Result<UserResponse> getUserById(@PathVariable("id") Long id);

    /**
     * 扣减用户余额
     *
     * @param userId 用户 ID
     * @param amount 扣减金额
     * @return 扣减结果
     */
    @PostMapping("/api/user/deduct-balance")
    Result<Void> deductBalance(@RequestParam("userId") Long userId, @RequestParam("amount") java.math.BigDecimal amount);

    /**
     * TCC Try: 冻结用户余额
     *
     * @param userId 用户 ID
     * @param amount 冻结金额
     * @return 冻结结果
     */
    @PostMapping("/api/user/tcc/try-freeze")
    Result<Boolean> tryFreeze(@RequestParam("userId") Long userId, @RequestParam("amount") java.math.BigDecimal amount);

    /**
     * TCC Confirm: 确认扣减余额
     *
     * @param orderId 订单 ID
     * @return 确认结果
     */
    @PostMapping("/api/user/tcc/confirm-freeze")
    Result<Boolean> confirmFreeze(@RequestParam("orderId") Long orderId);

    /**
     * TCC Cancel: 取消冻结余额
     *
     * @param orderId 订单 ID
     * @return 取消结果
     */
    @PostMapping("/api/user/tcc/cancel-freeze")
    Result<Boolean> cancelFreeze(@RequestParam("orderId") Long orderId);
}
