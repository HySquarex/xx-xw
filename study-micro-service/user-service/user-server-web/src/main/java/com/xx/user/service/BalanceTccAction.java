package com.xx.user.service;

import io.seata.rm.tcc.api.BusinessActionContext;
import io.seata.rm.tcc.api.BusinessActionContextParameter;
import io.seata.rm.tcc.api.LocalTCC;
import io.seata.rm.tcc.api.TwoPhaseBusinessAction;
import com.xx.micro.common.exception.BusinessException;
import com.xx.user.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * 用户余额 TCC 动作类
 * <p>
 * 实现 TCC 模式：Try-Confirm-Cancel
 * 用于分布式事务中的余额扣减操作
 * </p>
 */
@Slf4j
@Service
@LocalTCC
public class BalanceTccAction {

    @Autowired
    private UserService userService;

    /**
     * Try 阶段：冻结用户余额
     * <p>
     * 检查余额是否充足，如果充足则冻结相应金额
     * </p>
     *
     * @param businessActionContext 业务动作上下文
     * @param userId 用户 ID
     * @param amount 冻结金额
     * @return 是否成功
     */
    @TwoPhaseBusinessAction(name = "freezeBalance", commitMethod = "confirmFreeze", rollbackMethod = "cancelFreeze")
    public boolean tryFreeze(BusinessActionContext businessActionContext,
                            @BusinessActionContextParameter(paramName = "userId") Long userId,
                            @BusinessActionContextParameter(paramName = "amount") BigDecimal amount) {
        log.info("TCC Try: 开始冻结用户余额，userId={}, amount={}", userId, amount);

        // 查询用户
        User user = userService.getById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        // 检查可用余额（总余额 - 已冻结余额）
        BigDecimal availableBalance = user.getBalance().subtract(user.getFrozenBalance() != null ? user.getFrozenBalance() : BigDecimal.ZERO);
        if (availableBalance.compareTo(amount) < 0) {
            throw new BusinessException("用户可用余额不足");
        }

        // 冻结余额
        user.setFrozenBalance(user.getFrozenBalance().add(amount));
        boolean updated = userService.updateById(user);
        if (!updated) {
            throw new BusinessException("冻结余额失败");
        }

        log.info("TCC Try: 冻结余额成功，userId={}, amount={}", userId, amount);
        return true;
    }

    /**
     * Confirm 阶段：确认扣减余额
     * <p>
     * 将冻结的金额从冻结余额中扣减，并从总余额中扣减
     * </p>
     *
     * @param businessActionContext 业务动作上下文
     * @return 是否成功
     */
    public boolean confirmFreeze(BusinessActionContext businessActionContext) {
        Object userIdObj = businessActionContext.getActionContext("userId");
        Object amountObj = businessActionContext.getActionContext("amount");

        if (userIdObj == null) {
            throw new BusinessException("userId 上下文参数为空");
        }
        Long userId = userIdObj instanceof Long ? (Long) userIdObj : Long.valueOf(userIdObj.toString());
        BigDecimal amount = new BigDecimal(amountObj.toString());

        log.info("TCC Confirm: 开始确认扣减用户余额，userId={}, amount={}", userId, amount);

        // 查询用户
        User user = userService.getById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        // 扣减冻结余额和总余额
        user.setFrozenBalance(user.getFrozenBalance().subtract(amount));
        user.setBalance(user.getBalance().subtract(amount));

        boolean updated = userService.updateById(user);
        if (!updated) {
            throw new BusinessException("确认扣减余额失败");
        }

        log.info("TCC Confirm: 确认扣减余额成功，userId={}, amount={}", userId, amount);
        return true;
    }

    /**
     * Cancel 阶段：取消冻结余额
     * <p>
     * 释放之前冻结的金额
     * </p>
     *
     * @param businessActionContext 业务动作上下文
     * @return 是否成功
     */
    public boolean cancelFreeze(BusinessActionContext businessActionContext) {
        Object userIdObj = businessActionContext.getActionContext("userId");
        Object amountObj = businessActionContext.getActionContext("amount");

        if (userIdObj == null) {
            log.warn("TCC Cancel: userId 上下文参数为空，跳过取消操作");
            return true; // Cancel 阶段应该幂等
        }
        Long userId = userIdObj instanceof Long ? (Long) userIdObj : Long.valueOf(userIdObj.toString());
        BigDecimal amount = new BigDecimal(String.valueOf(amountObj));

        log.info("TCC Cancel: 开始取消冻结用户余额，userId={}, amount={}", userId, amount);

        // 查询用户
        User user = userService.getById(userId);
        if (user == null) {
            // 用户不存在，可能是数据问题，但Cancel阶段应该幂等
            log.warn("TCC Cancel: 用户不存在，userId={}", userId);
            return true;
        }

        // 释放冻结余额
        if (user.getFrozenBalance() != null && user.getFrozenBalance().compareTo(amount) >= 0) {
            user.setFrozenBalance(user.getFrozenBalance().subtract(amount));
            boolean updated = userService.updateById(user);
            if (!updated) {
                throw new BusinessException("取消冻结余额失败");
            }
        } else {
            log.warn("TCC Cancel: 冻结余额不足，userId={}, frozenBalance={}, amount={}",
                    userId, user.getFrozenBalance(), amount);
        }

        log.info("TCC Cancel: 取消冻结余额成功，userId={}, amount={}", userId, amount);
        return true;
    }
}
