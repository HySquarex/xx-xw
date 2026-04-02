package com.xx.order.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.xx.micro.common.result.Result;
import com.xx.order.dto.CreateOrderRequest;
import com.xx.order.dto.OrderResponse;
import com.xx.order.service.OrderService;
import com.xx.order.client.UserClient;
import com.xx.order.service.OrderTccActionImpl;
import io.seata.spring.annotation.GlobalTransactional;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 订单控制器
 * <p>
 * 提供订单相关的 HTTP 接口
 * </p>
 */
@Slf4j
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final UserClient userClient;
    private final OrderTccActionImpl orderTccAction;

    /**
     * 创建订单接口
     * <p>
     * POST /api/order/create
     * </p>
     *
     * @param request 创建订单请求参数（使用@Valid 进行校验）
     * @return 创建结果
     */
    @PostMapping("/create")
    public Result<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        log.info("接收到创建订单请求，用户 ID: {}", request.getUserId());
        OrderResponse response = orderService.createOrder(request);
        return Result.success("订单创建成功", response);
    }

    /**
     * 根据 ID 查询订单接口
     * <p>
     * GET /api/order/{id}
     * </p>
     *
     * @param id 订单 ID
     * @return 订单信息
     */
    @GetMapping("/{id}")
    @SentinelResource(value = "getOrderById", blockHandler = "blockHandlerForGetOrderById")
    public Result<OrderResponse> getOrderById(@PathVariable Long id) {
        log.debug("查询订单：{}", id);
        OrderResponse response = orderService.getOrderById(id);
        return Result.success(response);
    }

    public Result<OrderResponse> blockHandlerForGetOrderById(Long id, BlockException e) {
        log.error("查询订单 {} 时发生异常：{}", id, e.getLocalizedMessage());
        return Result.error("当前查询人数过多，请稍后再试");
    }

    /**
     * 健康检查接口
     * <p>
     * GET /api/order/health
     * </p>
     *
     * @return 健康状态
     */
    @GetMapping("/health")
    public Result<String> health() {
        return Result.success("order-service is running");
    }

    /**
     * TCC 模式购买商品
     * <p>
     * POST /api/order/purchase
     * 使用 TCC 模式确保分布式事务一致性
     * </p>
     *
     * @param request 购买请求参数
     * @return 购买结果
     */
    @PostMapping("/purchase")
    @GlobalTransactional(rollbackFor = Exception.class)
    public Result<OrderResponse> purchase(@Valid @RequestBody CreateOrderRequest request) {
        log.info("开始 TCC 购买流程，用户 ID: {}, 商品: {}, 金额: {}", 
                 request.getUserId(), request.getProductName(), request.getAmount());

        // 1. 调用本地 TCC Try: 创建订单（Seata 会自动处理 Confirm/Cancel）
        Long orderId = orderTccAction.tryCreate(null,request.getUserId(), request.getProductName(), request.getAmount());

        // 2. 调用用户服务 TCC Try: 冻结余额
        var freezeResult = userClient.tryFreeze(request.getUserId(), request.getAmount());
        if (freezeResult == null || freezeResult.getCode() != 200 || !Boolean.TRUE.equals(freezeResult.getData())) {
            throw new RuntimeException("冻结用户余额失败: " + (freezeResult != null ? freezeResult.getMessage() : "服务无响应"));
        }

        // 3. 返回订单信息（Confirm 阶段会由 Seata 自动调用）
        OrderResponse response = new OrderResponse();
        response.setId(orderId);
        response.setUserId(request.getUserId());
        response.setProductName(request.getProductName());
        response.setAmount(request.getAmount());
        response.setStatus(1); // 已支付

        log.info("TCC 购买流程 Try 阶段完成，订单 ID: {}", orderId);
        return Result.success("购买成功", response);
    }
}
