package com.study.mpp.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.study.mpp.entity.Order;
import com.study.mpp.service.OrderService;
import com.study.mpp.mapper.OrderMapper;
import org.springframework.stereotype.Service;

/**
* @author hyy
* @description 针对表【tb_order(电商订单表)】的数据库操作Service实现
* @createDate 2026-02-20 09:17:31
*/
@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order>
    implements OrderService{

}




