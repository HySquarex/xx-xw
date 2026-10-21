package com.xx.i18n.business;

import com.xx.i18n.common.BusinessException;
import com.xx.i18n.common.CommonResult;
import com.xx.i18n.framework.i18n.core.LocaleContextHolder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import org.springframework.context.MessageSource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 第一阶段：演示请求语言、静态文案、业务异常和参数校验。
 * 请求与响应日志由 RequestResponseLogFilter 统一记录。
 */
@RestController
@RequestMapping("/demo")
public class DemoController {

    private final MessageSource messages;

    /**
     * 创建静态国际化示例控制器。
     *
     * @param messages 合并公共组件与业务模块资源的消息源
     */
    public DemoController(MessageSource messages) {
        this.messages = messages;
    }

    /**
     * 按请求语言返回带商品编号的业务错误文案。
     *
     * @return 本接口通过统一异常处理器返回错误响应
     * @throws BusinessException 商品不存在时抛出示例业务异常
     */
    @GetMapping("/error")
    public CommonResult<Void> error() {
        throw new BusinessException(4001, "error.product.not-found", 99);
    }

    /**
     * 校验商品名称；校验失败文案使用当前请求语言。
     *
     * @param request 待校验的商品表单
     * @return 校验通过的商品表单
     */
    @PostMapping("/validate")
    public CommonResult<CreateProduct> validate(@RequestBody @Valid CreateProduct request) {
        return CommonResult.success(request);
    }

    /**
     * 返回当前请求语言及对应的欢迎文案。
     *
     * @return 规范化的语言标签和静态资源文案
     */
    @GetMapping("/locale")
    public CommonResult<Map<String, String>> locale() {
        var locale = LocaleContextHolder.getLocale();
        return CommonResult.success(Map.of("language", locale.toLanguageTag(), "message",
                messages.getMessage("demo.welcome", null, "欢迎", locale)));
    }

    /**
     * 参数校验示例表单。
     *
     * @param name 商品名称
     */
    public record CreateProduct(@NotBlank(message = "{validation.product.name}") String name) {
    }
}
