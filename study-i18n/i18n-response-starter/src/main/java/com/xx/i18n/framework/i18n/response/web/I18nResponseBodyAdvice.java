package com.xx.i18n.framework.i18n.response.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.annotation.JsonView;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xx.i18n.common.CommonResult;
import com.xx.i18n.framework.i18n.core.I18nLocaleUtils;
import com.xx.i18n.framework.i18n.core.LocaleContextHolder;
import com.xx.i18n.framework.i18n.response.annotation.I18nResponse;
import com.xx.i18n.framework.i18n.response.core.ResponseTranslator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.MethodParameter;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.http.converter.json.MappingJacksonValue;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * 在 JSON 写出前翻译显式声明的字段；翻译失败时返回未修改的原对象。
 * @ControllerAdvice	让 Spring MVC 将这个 Bean 识别为 Controller 的全局增强组件
 * implements ResponseBodyAdvice<Object>	按 Spring MVC 约定，提供“响应正文写出之前”的处理方法
 */
@Slf4j
@ControllerAdvice
public class I18nResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    private final ResponseTranslator translator;
    private final ObjectMapper mapper;

    /**
     * 创建响应翻译 Advice。
     *
     * @param translator 字段翻译器
     * @param mapper MVC 使用的 JSON 映射器
     */
    public I18nResponseBodyAdvice(ResponseTranslator translator, ObjectMapper mapper) {
        this.translator = translator;
        this.mapper = mapper;
    }

    /**
     * 处理 Jackson JSON 响应，并在直接文本模式下支持字符串转换器。
     *
     * returnType 的名字容易让人以为它就是 Controller 返回的对象，但它实际上是Controller 方法返回值位置的描述信息。
     * 通过 returnType，可以查询：
     * - 对应哪个 Controller 方法。
     * - 方法上有什么注解。
     * - 方法属于哪个类。
     * - 方法声明的返回类型是什么。
     * 不包含具体的返回数据
     *
     * @param returnType Controller 返回值元信息
     * @param converterType MVC 选择的消息转换器
     * @return 是否进入响应翻译链路 也就是beforeBodyWrite方法，返回true进入，false 不进入
     */
    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        I18nResponse configuration = annotation(returnType);
        return configuration != null
                && !returnType.hasMethodAnnotation(JsonView.class)
                /**
                 * A.class.isAssignableFrom(B.class) 可以理解为：
                 * B 类型的对象，能不能赋值给 A 类型的变量？
                 *
                 * 因此，这里检查的是：
                 * 当前转换器是不是 MappingJackson2HttpMessageConverter，或者它的子类？
                 */
                && (MappingJackson2HttpMessageConverter.class.isAssignableFrom(converterType)
                    || configuration.mode() == I18nResponse.Mode.DATA_TEXT
                        && StringHttpMessageConverter.class.isAssignableFrom(converterType));
    }

    /**
     * 按当前请求语言翻译响应，简体中文直接放行。
     *
     * @param body Controller 返回对象
     * @param returnType Controller 返回值元信息
     * @param contentType 响应内容类型
     * @param converterType 消息转换器类型
     * @param request 当前请求
     * @param response 当前响应
     * @return 翻译后的响应或原对象
     */
    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType contentType,
            Class<? extends HttpMessageConverter<?>> converterType, ServerHttpRequest request,
            ServerHttpResponse response) {
        var target = LocaleContextHolder.getLocale();
        // JSON 副本没有原对象的视图元信息，携带视图或过滤规则的包装响应交给原转换器。
        if (body == null || body instanceof MappingJacksonValue || I18nLocaleUtils.ZH_CN.equals(target)) {
            return body;
        }
        try {
            I18nResponse configuration = annotation(returnType);
            JsonNode translated = translator.translate(body, target, configuration.scene(), configuration.mode());
            if (body instanceof String) {
                // 已选中的字符串转换器需要 String；Jackson 转换器也会按原类型写出 JSON 字符串。
                return translated.textValue();
            }
            if (body instanceof CommonResult<?>) {
                return mapper.treeToValue(translated, CommonResult.class);
            }
            return translated;
        } catch (RuntimeException | JsonProcessingException exception) {
            log.error("Response translation failed; retaining original response, target={}", target, exception);
            return body;
        }
    }

    /**
     * 获取方法上的翻译声明，未声明时使用类级声明。
     *
     * @param returnType Controller 返回值元信息
     * @return 翻译注解，未声明时为 null
     */
    private I18nResponse annotation(MethodParameter returnType) {
        I18nResponse method = returnType.getMethodAnnotation(I18nResponse.class);
        if (method != null) {
            return method;
        }
        //取得当前方法所属的 Controller 类，再查找类上的 @I18nResponse。
        return AnnotatedElementUtils.findMergedAnnotation(returnType.getContainingClass(), I18nResponse.class);
    }
}
