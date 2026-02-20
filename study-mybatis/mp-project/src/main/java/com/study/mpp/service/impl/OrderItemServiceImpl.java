package com.study.mpp.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.study.mpp.entity.OrderItem;
import com.study.mpp.service.OrderItemService;
import com.study.mpp.mapper.OrderItemMapper;
import org.springframework.stereotype.Service;

/**
* @author hyy
* @description 针对表【tb_order_item(订单商品关联表)】的数据库操作Service实现
* @createDate 2026-02-20 09:17:31
*/
@Service
public class OrderItemServiceImpl extends ServiceImpl<OrderItemMapper, OrderItem>
    implements OrderItemService{

}




