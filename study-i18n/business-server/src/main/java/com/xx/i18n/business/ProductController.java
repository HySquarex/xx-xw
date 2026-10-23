package com.xx.i18n.business;

import com.xx.i18n.common.CommonResult;
import com.xx.i18n.framework.i18n.response.annotation.I18nResponse;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 自动响应翻译商品示例；HTTP 请求和最终响应由统一过滤器记录。
 */
@RestController
@RequestMapping("/demo/products")
public class ProductController {

    /**
     * 演示包装响应、商品列表及同一商品的重复引用。
     *
     * @return 按请求语言翻译声明字段的商品列表
     */
    @GetMapping
    @I18nResponse(scene = "business.product")
    public CommonResult<List<ProductVO>> products() {
        ProductVO product = product("健康茶");
        // 同一个product 放入两次验证重复数据翻译问题
        return CommonResult.success(List.of(product, product));
    }

    /**
     * 演示接口未启用翻译时，即使 VO 字段有注解也保持原文。
     *
     * @return 原始中文商品
     */
    @GetMapping("/plain")
    public CommonResult<ProductVO> plain() {
        return CommonResult.success(product("健康茶"));
    }

    /**
     * 演示新原文：中心可生成译文，供应商关闭且未录入时保留原文。
     *
     * @return 按中心可用译文回填的商品，缺失项保留原文
     */
    @GetMapping("/unknown")
    @I18nResponse(scene = "business.product")
    public CommonResult<ProductVO> unknown() {
        return CommonResult.success(product("演示词典未收录的中文"));
    }

    /**
     * 演示直接翻译 CommonResult 的字符串 data，外层消息保持原样。
     *
     * @return 按请求语言翻译的商品说明
     */
    @GetMapping("/text")
    @I18nResponse(scene = "business.product", mode = I18nResponse.Mode.DATA_TEXT)
    public CommonResult<String> text() {
        return CommonResult.success("帮助保持健康");
    }

    /**
     * 演示直接返回字符串时的翻译，响应保持纯文本格式。
     *
     * @return 按请求语言翻译的商品说明文本
     */
    @GetMapping(value = "/text/raw", produces = "text/plain;charset=UTF-8")
    @I18nResponse(scene = "business.product", mode = I18nResponse.Mode.DATA_TEXT)
    public String rawText() {
        return "帮助保持健康";
    }

    /**
     * 创建商品；编码刻意与商品名相同，观察未标注字段是否保持原值。
     *
     * @param name 商品名称
     * @return 新建的示例商品
     */
    private ProductVO product(String name) {
        return new ProductVO(1L, name, "帮助保持健康", List.of("精选商品", "精选商品"),
                "健康茶", new BigDecimal("29.90"), "https://example.invalid/商品图片.png");
    }
}
