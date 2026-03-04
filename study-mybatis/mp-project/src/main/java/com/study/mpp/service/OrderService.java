package com.study.mpp.service;

import com.study.mpp.entity.Order;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author hyy
* @description 针对表【tb_order(电商订单表)】的数据库操作Service
* @createDate 2026-02-20 09:17:31
*/
public interface OrderService extends IService<Order> {

    /**
     * 分页查询订单列表（支持多种搜索条件）
     * 
     * @param page 分页参数
     * @param orderSn 订单编号（模糊搜索）
     * @param userName 用户名（模糊搜索）
     * @param userPhone 用户手机号（模糊搜索）
     * @param orderStatus 订单状态（精确匹配）
     * @param payStatus 支付状态（精确匹配）
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 分页结果
     */
    Page<Order> getOrderList(Page<Order> page, 
                           String orderSn, 
                           String userName, 
                           String userPhone,
                           Integer orderStatus,
                           Integer payStatus,
                           String startTime,
                           String endTime);
}
