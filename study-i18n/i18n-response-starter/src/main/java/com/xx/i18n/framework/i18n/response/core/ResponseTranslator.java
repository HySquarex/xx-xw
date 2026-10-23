package com.xx.i18n.framework.i18n.response.core;

import cn.hutool.crypto.digest.DigestUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xx.i18n.framework.i18n.core.I18nLocaleUtils;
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
     * 在响应副本上翻译注解字段，缺失或空白译文保留原值。
     *
     * @param body 原始响应对象
     * @param target 目标语言
     * @param scene 业务场景
     * @return 翻译后的 JSON 副本
     * @throws JsonProcessingException 引擎调用日志无法序列化时抛出
     */
    public JsonNode translate(Object body, Locale target, String scene) throws JsonProcessingException {
        // 原始响应转成一个json树
        JsonNode root = mapper.valueToTree(body);
        // 查找待翻译的字段，并放到slots中
        List<TextSlot> slots = collector.collect(body, root);
        // 去重
        Map<String, String> unique = new LinkedHashMap<>();
        for (TextSlot slot : slots) {
            if (!slot.text().isBlank()) {
                unique.putIfAbsent(DigestUtil.sha256Hex(slot.text()), slot.text());
            }
        }
        if (unique.isEmpty()) {
            return root;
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
        return root;
    }
}
