package com.xx.order.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 创建订单请求 DTO
 * <p>
 * 用于接收前端传递的创建订单参数，并进行校验
 * </p>
 */
@Data
public class CreateOrderRequest implements Serializable {

    /**
     * 用户 ID（必填）
     */
    @NotNull(message = "用户 ID 不能为空")
    private Long userId;

    /**
     * 商品名称（必填）
     */
    @NotBlank(message = "商品名称不能为空")
    private String productName;

    /**
     * 订单金额（必填，必须大于 0）
     */
    @NotNull(message = "订单金额不能为空")
    @DecimalMin(value = "0.01", message = "订单金额必须大于 0")
    private BigDecimal amount;

    /**
     * 备注信息（可选）
     */
    private String remark;
}
