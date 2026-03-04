package com.study.mpp.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.study.mpp.entity.Order;
import com.study.mpp.service.OrderService;
import com.study.starter.common.web.base.R;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * @author hyy
 * @description 订单管理控制器 - 提供电商后台订单列表查询接口
 * @createDate 2026-02-20
 */
@RestController
@RequestMapping("/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    /**
     * 分页查询订单列表
     * 
     * @param pageNum 当前页码，默认1
     * @param pageSize 每页大小，默认10
     * @param orderSn 订单编号（模糊搜索）
     * @param userName 用户名（模糊搜索）
     * @param userPhone 用户手机号（模糊搜索）
     * @param orderStatus 订单状态（0=待付款，1=待发货，2=待收货，3=已完成，4=已取消）
     * @param payStatus 支付状态（0=未支付，1=已支付，2=退款中，3=已退款）
     * @param startTime 开始时间（格式：yyyy-MM-dd HH:mm:ss）
     * @param endTime 结束时间（格式：yyyy-MM-dd HH:mm:ss）
     * @return 订单分页列表
     */
    @GetMapping("/list")
    public R<Page<Order>> getOrderList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String orderSn,
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) String userPhone,
            @RequestParam(required = false) Integer orderStatus,
            @RequestParam(required = false) Integer payStatus,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        
        try {
            Page<Order> page = new Page<>(pageNum, pageSize);
            Page<Order> orderPage = orderService.getOrderList(
                page, orderSn, userName, userPhone, 
                orderStatus, payStatus, startTime, endTime
            );
            
            return R.success(orderPage);
            
        } catch (Exception e) {
            return R.fail("查询失败：" + e.getMessage());
        }
    }

    /**
     * 获取订单状态枚举值说明
     */
    @GetMapping("/status-info")
    public R<Map<String, Object>> getOrderStatusInfo() {
        try {
            Map<String, String> orderStatusMap = new java.util.HashMap<>();
            orderStatusMap.put("0", "待付款");
            orderStatusMap.put("1", "待发货");
            orderStatusMap.put("2", "待收货");
            orderStatusMap.put("3", "已完成");
            orderStatusMap.put("4", "已取消");
            
            Map<String, String> payStatusMap = new java.util.HashMap<>();
            payStatusMap.put("0", "未支付");
            payStatusMap.put("1", "已支付");
            payStatusMap.put("2", "退款中");
            payStatusMap.put("3", "已退款");
            
            Map<String, String> payTypeMap = new java.util.HashMap<>();
            payTypeMap.put("1", "微信支付");
            payTypeMap.put("2", "支付宝");
            payTypeMap.put("3", "银行卡");
            
            Map<String, Object> result = new java.util.HashMap<>();
            result.put("orderStatus", orderStatusMap);
            result.put("payStatus", payStatusMap);
            result.put("payType", payTypeMap);
            
            return R.success(result);
            
        } catch (Exception e) {
            return R.fail("获取状态信息失败：" + e.getMessage());
        }
    }
}