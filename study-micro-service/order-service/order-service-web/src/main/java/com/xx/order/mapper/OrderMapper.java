package com.xx.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xx.order.entity.Order;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单 Mapper 接口
 * <p>
 * 继承 MyBatis Plus 的 BaseMapper，获得基础 CRUD 能力
 * </p>
 */
@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    // 可在此添加自定义 SQL 方法
    // 例如：根据订单号查询
    // Order selectByOrderNo(String orderNo);
}
