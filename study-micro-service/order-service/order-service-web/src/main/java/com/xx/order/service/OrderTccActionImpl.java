package com.xx.order.service;

import com.xx.micro.common.exception.BusinessException;
import com.xx.order.entity.Order;
import io.seata.core.context.RootContext;
import io.seata.rm.tcc.api.BusinessActionContext;
import io.seata.rm.tcc.api.BusinessActionContextParameter;
import io.seata.rm.tcc.api.LocalTCC;
import io.seata.rm.tcc.api.TwoPhaseBusinessAction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * 订单 TCC 动作实现类
 * <p>
 * 实现 TCC 模式：Try-Confirm-Cancel
 * 用于分布式事务中的订单创建操作
 * </p>
 */
@Slf4j
@Service
@LocalTCC
public class OrderTccActionImpl {

    @Autowired
    private OrderService orderService;

    /**
     * Try 阶段：预创建订单
     * <p>
     * 创建订单但状态为预创建（冻结状态）
     * </p>
     *
     * @param userId 用户 ID
     * @param productName 商品名称
     * @param amount 订单金额
     * @return 订单 ID
     */

    @TwoPhaseBusinessAction(name = "createOrder", commitMethod = "confirmCreate", rollbackMethod = "cancelCreate")
    public Long tryCreate(
            BusinessActionContext businessActionContext,
            @BusinessActionContextParameter(paramName = "userId") Long userId, 
            @BusinessActionContextParameter(paramName = "productName") String productName, 
            @BusinessActionContextParameter(paramName = "amount") BigDecimal amount) {
        log.info("TCC Try: 开始预创建订单，userId={}, productName={}, amount={}", userId, productName, amount);

        // 创建订单对象
        Order order = new Order();
        order.setUserId(userId);
        order.setProductName(productName);
        order.setAmount(amount);
        order.setOrderNo(cn.hutool.core.util.IdUtil.getSnowflakeNextIdStr());
        order.setStatus(0); // 预创建状态，可以用特殊状态表示冻结

        // 保存订单
        boolean saved = orderService.save(order);
        if (!saved) {
            throw new BusinessException("预创建订单失败");
        }

        // 将 orderId 放入 actionContext 中，这样 Confirm/Cancel 阶段可以获取
        businessActionContext.getActionContext().put("orderId", order.getId());
        // 必须设置否则orderid无法传递到confirm和cancel方法中
        businessActionContext.setUpdated(true);

        log.info("TCC Try: 预创建订单成功，orderId={}, orderNo={}", order.getId(), order.getOrderNo());
        return order.getId();
    }

    /**
     * Confirm 阶段：确认创建订单
     * <p>
     * 将订单状态更新为已确认
     * </p>
     *
     * @param businessActionContext 业务动作上下文
     * @return 是否成功
     */
    public boolean confirmCreate(BusinessActionContext businessActionContext) {
        // 打印所有可用的上下文参数，便于调试
        log.info("TCC Confirm: 开始执行，actionName={}, xid={}, actionContext={}", 
                businessActionContext.getActionName(), 
                businessActionContext.getXid(),
                businessActionContext.getActionContext());
        
        // 从 actionContext 中获取参数
        Object orderIdObj = businessActionContext.getActionContext("orderId");
        Object userIdObj = businessActionContext.getActionContext("userId");
        Object productNameObj = businessActionContext.getActionContext("productName");
        Object amountObj = businessActionContext.getActionContext("amount");

        log.info("TCC Confirm: 获取参数 - orderIdObj={}, userIdObj={}, productNameObj={}, amountObj={}", 
                orderIdObj, userIdObj, productNameObj, amountObj);

        if (orderIdObj == null) {
            log.warn("TCC Confirm: orderId 为空，无法确认订单");
            return true;
        }

        Long orderId = orderIdObj instanceof Long ? (Long) orderIdObj : Long.valueOf(orderIdObj.toString());
        Long userId = userIdObj instanceof Long ? (Long) userIdObj : Long.valueOf(userIdObj.toString());
        String productName = (String) productNameObj;
        BigDecimal amount = new BigDecimal(amountObj.toString());

        log.info("TCC Confirm: 开始确认创建订单，orderId={}, userId={}, productName={}, amount={}", orderId, userId, productName, amount);

        // 查询订单
        Order order = orderService.getById(orderId);
        if (order == null) {
            log.warn("TCC Confirm: 订单不存在，orderId={}", orderId);
            return true;
        }

        // 更新订单状态为已支付（或已确认）
        order.setStatus(1); // 已支付
        boolean updated = orderService.updateById(order);
        if (!updated) {
            throw new BusinessException("确认创建订单失败");
        }

        log.info("TCC Confirm: 确认创建订单成功，orderId={}", orderId);
        return true;
    }

    /**
     * Cancel 阶段：取消创建订单
     * <p>
     * 删除预创建的订单
     * </p>
     *
     * @param businessActionContext 业务动作上下文
     * @return 是否成功
     */
    public boolean cancelCreate(BusinessActionContext businessActionContext) {
        // 打印所有可用的上下文参数，便于调试
        log.info("TCC Cancel: 开始执行，actionName={}, xid={}, actionContext={}", 
                businessActionContext.getActionName(), 
                businessActionContext.getXid(),
                businessActionContext.getActionContext());
        
        // 从 actionContext 中获取参数
        Object orderIdObj = businessActionContext.getActionContext("orderId");
        Object userIdObj = businessActionContext.getActionContext("userId");
        Object productNameObj = businessActionContext.getActionContext("productName");
        Object amountObj = businessActionContext.getActionContext("amount");

        log.info("TCC Cancel: 获取参数 - orderIdObj={}, userIdObj={}, productNameObj={}, amountObj={}", 
                orderIdObj, userIdObj, productNameObj, amountObj);

        if (orderIdObj == null) {
            log.warn("TCC Cancel: orderId 为空，跳过取消操作");
            return true; // Cancel 阶段应该幂等
        }

        Long orderId = orderIdObj instanceof Long ? (Long) orderIdObj : Long.valueOf(orderIdObj.toString());
        Long userId = userIdObj instanceof Long ? (Long) userIdObj : Long.valueOf(userIdObj.toString());
        String productName = (String) productNameObj;
        BigDecimal amount = (BigDecimal) amountObj;

        log.info("TCC Cancel: 开始取消创建订单，orderId={}, userId={}, productName={}, amount={}", orderId, userId, productName, amount);

        // 删除订单
        boolean removed = orderService.removeById(orderId);
        if (!removed) {
            log.warn("TCC Cancel: 删除订单失败，可能已被删除，orderId={}", orderId);
        }

        log.info("TCC Cancel: 取消创建订单成功，orderId={}", orderId);
        return true;
    }
}
