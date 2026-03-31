package com.xx.user.controller;

import com.xx.micro.common.result.Result;
import com.xx.user.service.BalanceTccAction;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * 用户 TCC 控制器
 * <p>
 * 提供 TCC 相关的 HTTP 接口，用于跨服务调用
 * 注意：这里模拟 TCC 行为，实际为普通事务操作
 * </p>
 */
@Slf4j
@RestController
@RequestMapping("/api/user/tcc")
@RequiredArgsConstructor
public class UserTccController {

    private final BalanceTccAction balanceTccAction;

    /**
     * TCC Try: 冻结用户余额
     * <p>
     * POST /api/user/tcc/try-freeze
     * </p>
     *
     * @param userId 用户 ID
     * @param amount 冻结金额
     * @return 是否成功
     */
    @PostMapping("/try-freeze")
    public Result<Boolean> tryFreeze(@RequestParam Long userId, @RequestParam BigDecimal amount) {
        log.info("TCC Try Freeze: userId={}, amount={}", userId, amount);
            
        // 调用 BalanceTccAction 的 tryFreeze 方法
        // Seata 会拦截这个方法并管理后续的 Confirm/Cancel
        boolean result = balanceTccAction.tryFreeze(null, userId, amount);
            
        return result ? Result.success("冻结成功", true) : Result.error("冻结失败");
    }

    /**
     * TCC Confirm: 确认扣减余额
     * <p>
     * POST /api/user/tcc/confirm-freeze
     * </p>
     *
     * @param userId 用户 ID
     * @param amount 扣减金额
     * @return 是否成功
     */
    @PostMapping("/confirm-freeze")
    public Result<Boolean> confirmFreeze(@RequestParam Long userId, @RequestParam BigDecimal amount) {
        log.info("TCC Confirm Freeze: userId={}, amount={}", userId, amount);
            
        // 注意：这个方法不会被直接调用
        // Seata 会在事务提交时自动调用 BalanceTccAction.confirmFreeze()
        log.warn("Confirm 方法被 HTTP 调用，但应该由 Seata 自动触发");
            
        return Result.success("确认请求已接收（实际由 Seata 处理）", true);
    }

    /**
     * TCC Cancel: 取消冻结余额
     * <p>
     * POST /api/user/tcc/cancel-freeze
     * </p>
     *
     * @param userId 用户 ID
     * @param amount 取消冻结金额
     * @return 是否成功
     */
    @PostMapping("/cancel-freeze")
    public Result<Boolean> cancelFreeze(@RequestParam Long userId, @RequestParam BigDecimal amount) {
        log.info("TCC Cancel Freeze: userId={}, amount={}", userId, amount);
            
        // 注意：这个方法不会被直接调用
        // Seata 会在事务回滚时自动调用 BalanceTccAction.cancelFreeze()
        log.warn("Cancel 方法被 HTTP 调用，但应该由 Seata 自动触发");
            
        return Result.success("取消请求已接收（实际由 Seata 处理）", true);
    }
}
