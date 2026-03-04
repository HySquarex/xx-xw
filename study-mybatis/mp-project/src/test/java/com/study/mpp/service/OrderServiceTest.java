package com.study.mpp.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.study.mpp.entity.Order;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.Date;

@SpringBootTest
public class OrderServiceTest {

    @Autowired
    private OrderService orderService;

    @Test
    public void testGetOrderList() {
        // 测试分页查询
        Page<Order> page = new Page<>(1, 10);
        
        Page<Order> result = orderService.getOrderList(
            page,
            "ORDER2024",           // 订单编号模糊搜索
            "张三",               // 用户名模糊搜索
            "138",                // 手机号模糊搜索
            1,                    // 订单状态：1=待发货
            1,                    // 支付状态：1=已支付
            "2024-01-01 00:00:00", // 开始时间
            "2024-12-31 23:59:59"  // 结束时间
        );
        
        System.out.println("总记录数：" + result.getTotal());
        System.out.println("当前页记录数：" + result.getRecords().size());
        System.out.println("订单列表：");
        result.getRecords().forEach(order -> {
            System.out.println("订单ID: " + order.getOrderId() + 
                             ", 订单编号: " + order.getOrderSn() + 
                             ", 用户名: " + order.getUserName() +
                             ", 订单状态: " + order.getOrderStatus() +
                             ", 支付状态: " + order.getPayStatus());
        });
    }

    @Test
    public void testInsertSampleData() {
        // 插入测试数据
        Order order = new Order();
        order.setOrderSn("ORDER20240220001");
        order.setUserId(1L);
        order.setUserName("张三");
        order.setUserPhone("13800138001");
        order.setUserAddress("北京市朝阳区xxx街道");
        order.setTotalAmount(new BigDecimal("299.00"));
        order.setGoodsAmount(new BigDecimal("299.00"));
        order.setFreightAmount(new BigDecimal("0.00"));
        order.setDiscountAmount(new BigDecimal("0.00"));
        order.setPayAmount(new BigDecimal("299.00"));
        order.setPayType(1); // 微信支付
        order.setPayStatus(1); // 已支付
        order.setOrderStatus(1); // 待发货
        order.setDeliveryStatus(0); // 未发货
        order.setCreateTime(new Date());
        order.setUpdateTime(new Date());
        
        boolean saveResult = orderService.save(order);
        System.out.println("插入结果：" + saveResult);
    }
}