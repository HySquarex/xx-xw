package com.xx.i18n.business;

import com.xx.i18n.framework.i18n.response.annotation.I18nField;
import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 商品响应：仅标注展示文案，编码、金额、链接保持原值。
 */
@Data
@AllArgsConstructor
public class ProductVO {

    private long id;

    @I18nField
    private String name;

    @I18nField
    private String description;

    @I18nField
    private List<String> tags;

    private String code;

    private BigDecimal price;

    private String imageUrl;
}
