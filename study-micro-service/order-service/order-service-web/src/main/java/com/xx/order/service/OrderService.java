package com.xx.order.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xx.order.dto.CreateOrderRequest;
import com.xx.order.dto.OrderResponse;

/**
 * 订单服务接口
 * <p>
 * 定义订单相关的业务操作方法
 * </p>
 */
public interface OrderService extends IService<com.xx.order.entity.Order> {

    /**
     * 创建订单（带分布式事务）
     *
     * @param request 创建订单请求参数
     * @return 创建的订单信息
     */
    OrderResponse createOrder(CreateOrderRequest request);

    /**
     * 根据 ID 查询订单
     *
     * @param id 订单 ID
     * @return 订单信息
     */
    OrderResponse getOrderById(Long id);

    /**
     * 根据订单号查询订单
     *
     * @param orderNo 订单号
     * @return 订单信息
     */
    OrderResponse getOrderByOrderNo(String orderNo);
}
