package com.xx.studydoris.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import lombok.Data;

/**
 * 两种协议共用的订单实体，主键由示例数据显式提供。
 */
@Data
@TableName(value = "demo_order", schema = "doris_demo")
public class DemoOrder {

    @TableId(type = IdType.INPUT)
    private Long id;
    private String customerName;
    private BigDecimal amount;
    private String status;
}
