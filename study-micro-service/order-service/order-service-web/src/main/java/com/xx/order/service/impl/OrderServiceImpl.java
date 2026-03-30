package com.xx.order.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xx.micro.common.exception.BusinessException;
import com.xx.order.client.UserClient;
import com.xx.order.dto.CreateOrderRequest;
import com.xx.order.dto.OrderResponse;
import com.xx.order.entity.Order;
import com.xx.order.mapper.OrderMapper;
import com.xx.order.service.OrderService;

import com.xx.user.api.response.UserResponse;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * 订单服务实现类
 * <p>
 * 实现订单创建、查询等业务逻辑
 * 使用@GlobalTransactional 注解实现分布式事务
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    private final UserClient userClient;

    /**
     * 创建订单（带分布式事务）
     * <p>
     * 1. 验证用户是否存在
     * 2. 扣减用户余额
     * 3. 生成订单号
     * 4. 保存订单
     * 5. 如果失败则回滚整个事务（包括订单和用户余额）
     * </p>
     *
     * @param request 创建订单请求参数
     * @return 创建的订单信息
     */
    @Override
    @GlobalTransactional(rollbackFor = Exception.class)  // Seata 全局事务注解
    public OrderResponse createOrder(CreateOrderRequest request) {
        log.info("开始创建订单，用户 ID: {}, 商品：{}, 金额：{}", 
                 request.getUserId(), request.getProductName(), request.getAmount());

        // 1. 调用用户服务，验证用户是否存在（Feign 远程调用）
        UserResponse user = userClient.getUserById(request.getUserId()).getData();
        if (user == null || user.getId() == null) {
            log.error("用户不存在，ID: {}", request.getUserId());
            throw new BusinessException("用户不存在");
        }

        // 2. 扣减用户余额（这是写操作，需要分布式事务）
        var deductResult = userClient.deductBalance(request.getUserId(), request.getAmount());
        if (deductResult == null || deductResult.getCode() != 200) {
            String errorMsg = deductResult != null ? deductResult.getMessage() : "扣减余额服务无响应";
            log.error("扣减余额失败：{}", errorMsg);
            throw new BusinessException("扣减余额失败：" + errorMsg);
        }
        log.info("扣减用户余额成功：userId={}, amount={}", request.getUserId(), request.getAmount());

        // 3. 创建订单对象
        Order order = new Order();
        BeanUtils.copyProperties(request, order);

        // 4. 生成唯一订单号（雪花算法 + 时间戳）
        order.setOrderNo(IdUtil.getSnowflakeNextIdStr());

        // 5. 设置默认状态为待支付
        order.setStatus(0);

        // 6. 保存订单（如果失败，Seata 会回滚订单和用户余额）
        this.save(order);
        log.info("订单创建成功，订单号：{}", order.getOrderNo());

        // 模拟失败，看一下分布式事务是否会滚
        int i = 1 / 0;
        // 7. 返回响应
        return convertToResponse(order, user.getUsername());
    }

    /**
     * 根据 ID 查询订单
     *
     * @param id 订单 ID
     * @return 订单信息
     */
    @Override
    public OrderResponse getOrderById(Long id) {
        log.debug("根据 ID 查询订单：{}", id);

        Order order = this.getById(id);
        if (order == null) {
            log.warn("订单不存在，ID: {}", id);
            throw new BusinessException("订单不存在");
        }

        // 查询用户信息
        String username = "未知用户";
        try {
            UserResponse user = userClient.getUserById(order.getUserId()).getData();
            if (user != null && user.getUsername() != null) {
                username = user.getUsername();
            }
        } catch (Exception e) {
            log.warn("查询用户信息失败：{}", e.getMessage());
        }

        return convertToResponse(order, username);
    }

    /**
     * 根据订单号查询订单
     *
     * @param orderNo 订单号
     * @return 订单信息
     */
    @Override
    public OrderResponse getOrderByOrderNo(String orderNo) {
        log.debug("根据订单号查询：{}", orderNo);

        // TODO: 实现自定义 SQL 查询
        // Order order = orderMapper.selectByOrderNo(orderNo);

        throw new BusinessException("该功能暂未实现");
    }

    /**
     * 将 Order 实体转换为 OrderResponse
     *
     * @param order   订单实体
     * @param username 用户名
     * @return 订单响应 DTO
     */
    private OrderResponse convertToResponse(Order order, String username) {
        OrderResponse response = new OrderResponse();
        BeanUtils.copyProperties(order, response);
        response.setUsername(username);
        return response;
    }
}
