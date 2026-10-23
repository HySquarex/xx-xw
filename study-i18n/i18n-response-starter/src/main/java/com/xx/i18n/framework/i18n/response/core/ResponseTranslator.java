package com.xx.i18n.framework.i18n.response.core;

import cn.hutool.crypto.digest.DigestUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xx.i18n.common.CommonResult;
import com.xx.i18n.framework.i18n.core.I18nLocaleUtils;
import com.xx.i18n.framework.i18n.response.annotation.I18nResponse.Mode;
import com.xx.i18n.framework.i18n.response.spi.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * 收集响应字段、按原文哈希去重、调用翻译引擎并回填 JSON 副本。
 */
@Slf4j
public class ResponseTranslator {

    private final ObjectMapper mapper;
    private final TranslationEngine engine;
    private final AnnotationPathCollector collector;

    /**
     * 创建响应翻译器。
     *
     * @param mapper MVC 使用的 JSON 映射器
     * @param engine 可替换的批量翻译引擎
     */
    public ResponseTranslator(ObjectMapper mapper, TranslationEngine engine) {
        this.mapper = mapper;
        this.engine = engine;
        this.collector = new AnnotationPathCollector(mapper);
    }

    /**
     * 按模式翻译响应副本中的文本，缺失或空白译文保留原值。
     *
     * @param body 原始响应对象
     * @param target 目标语言
     * @param scene 业务场景
     * @param mode 待译文本的选择方式
     * @return 翻译后的 JSON 副本
     * @throws JsonProcessingException 引擎调用日志无法序列化时抛出
     */
    public JsonNode translate(Object body, Locale target, String scene, Mode mode) throws JsonProcessingException {
        // 文本根节点不可原地修改，临时放入 data 容器以复用 TextSlot 回填；返回时取出文本节点。
        boolean rawText = body instanceof String && mode == Mode.DATA_TEXT;
        // 如果返回的数据就是一个没有经过commonResult包裹的纯文本，就用这个纯文本构建一个jsonNode并进行后续的处理
        JsonNode root = rawText ? mapper.createObjectNode().put("data", (String) body) : mapper.valueToTree(body);
        // 根据模式收集待译位置，后续去重、引擎调用与回填共用同一条链路。
        List<TextSlot> slots = collectSlots(body, root, mode);
        // 去重
        Map<String, String> unique = new LinkedHashMap<>();
        for (TextSlot slot : slots) {
            if (!slot.text().isBlank()) {
                unique.putIfAbsent(DigestUtil.sha256Hex(slot.text()), slot.text());
            }
        }
        if (unique.isEmpty()) {
            return rawText ? root.get("data") : root;
        }
        // 构建翻译请求
        TranslationRequest request = new TranslationRequest(List.copyOf(unique.values()),
                I18nLocaleUtils.ZH_CN, target, scene);
        log.info("Translation engine request={}", mapper.writeValueAsString(request));
        //调用翻译引擎进行翻译
        TranslationResult result = engine.translate(request);
        log.info("Translation engine response={}", mapper.writeValueAsString(result));
        // 回写到槽中
        int translated = 0;
        for (TextSlot slot : slots) {
            String text = result.translations().get(DigestUtil.sha256Hex(slot.text()));
            if (text != null && !text.isBlank()) {
                slot.writer().accept(text);
                translated++;
            }
        }
        log.info("Response translation target={} scene={} slots={} unique={} translated={}",
                target, scene, slots.size(), unique.size(), translated);
        return rawText ? root.get("data") : root;
    }

    /**
     * 按模式收集注解字段、裸字符串或 CommonResult 中的单个字符串 data。
     *
     * @param body 原始响应对象
     * @param root 响应 JSON 副本；裸字符串使用临时 data 容器
     * @param mode 待译文本的选择方式
     * @return 待译位置；直接模式遇到非字符串 data 时返回空列表
     */
    private List<TextSlot> collectSlots(Object body, JsonNode root, Mode mode) {
        if (mode == Mode.DATA_TEXT) {
            if ((body instanceof String || body instanceof CommonResult<?> result && result.getData() instanceof String)
                    && root.path("data").isTextual()) {
                return List.of(new TextSlot(root.get("data").textValue(),
                        translated -> ((ObjectNode) root).put("data", translated)));
            }
            return List.of();
        }
        return collector.collect(body, root);
    }
}
