package com.study.mpp.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.study.mpp.entity.Order;
import com.study.mpp.service.OrderService;
import com.study.mpp.mapper.OrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
* @author hyy
* @description 针对表【tb_order(电商订单表)】的数据库操作Service实现
* @createDate 2026-02-20 09:17:31
*/
@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order>
    implements OrderService{

    @Override
    public Page<Order> getOrderList(Page<Order> page, 
                                  String orderSn, 
                                  String userName, 
                                  String userPhone,
                                  Integer orderStatus,
                                  Integer payStatus,
                                  String startTime,
                                  String endTime) {
        LambdaQueryWrapper<Order> queryWrapper = new LambdaQueryWrapper<>();

        // 订单编号模糊搜索
        if (StringUtils.hasText(orderSn)) {
            queryWrapper.like(Order::getOrderSn, orderSn);
        }

        // 用户名模糊搜索
        if (StringUtils.hasText(userName)) {
            queryWrapper.like(Order::getUserName, userName);
        }

        // 用户手机号模糊搜索
        if (StringUtils.hasText(userPhone)) {
            queryWrapper.like(Order::getUserPhone, userPhone);
        }

        // 订单状态精确匹配
        if (orderStatus != null) {
            queryWrapper.eq(Order::getOrderStatus, orderStatus);
        }

        // 支付状态精确匹配
        if (payStatus != null) {
            queryWrapper.eq(Order::getPayStatus, payStatus);
        }

        // 时间范围查询
        if (StringUtils.hasText(startTime)) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            LocalDateTime startDateTime = LocalDateTime.parse(startTime, formatter);
            queryWrapper.ge(Order::getCreateTime, startDateTime);
        }

        if (StringUtils.hasText(endTime)) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            LocalDateTime endDateTime = LocalDateTime.parse(endTime, formatter);
            queryWrapper.le(Order::getCreateTime, endDateTime);
        }

        // 按创建时间降序排列
        //queryWrapper.orderByDesc(Order::getCreateTime);

        page = this.page(page, queryWrapper);
        return page;
    }
}




