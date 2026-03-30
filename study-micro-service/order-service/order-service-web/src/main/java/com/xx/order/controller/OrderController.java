package com.xx.order.controller;

import com.xx.micro.common.result.Result;
import com.xx.order.dto.CreateOrderRequest;
import com.xx.order.dto.OrderResponse;
import com.xx.order.service.OrderService;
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
    public Result<OrderResponse> getOrderById(@PathVariable Long id) {
        log.debug("查询订单：{}", id);
        OrderResponse response = orderService.getOrderById(id);
        return Result.success(response);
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
}
