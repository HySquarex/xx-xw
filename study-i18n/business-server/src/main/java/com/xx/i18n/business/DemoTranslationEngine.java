package com.xx.i18n.business;

import cn.hutool.crypto.digest.DigestUtil;
import com.xx.i18n.framework.i18n.core.I18nLocaleUtils;
import com.xx.i18n.framework.i18n.response.spi.*;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * 第二阶段固定演示词典，只验证响应翻译链路，不具备机器翻译能力。
 * 调用入参与结果由 ResponseTranslator 统一记录，避免重复日志。
 */
@Component
public class DemoTranslationEngine implements TranslationEngine {

    // shortcut: 当前仅使用固定词典，进入翻译中心阶段后替换引擎实现。
    private static final Map<String, Map<String, String>> DICTIONARIES = Map.of(
            "en_US", Map.of("健康茶", "Wellness Tea", "帮助保持健康", "Helps maintain health", "精选商品", "Selected product"),
            "zh_TW", Map.of("健康茶", "健康茶", "帮助保持健康", "幫助保持健康", "精选商品", "精選商品"));

    /**
     * 从目标语言词典中查找原文，未收录的原文不放入结果。
     *
     * @param request 待译文本、源语言、目标语言和场景
     * @return 以原文 SHA-256 为键的已找到译文
     */
    @Override
    public TranslationResult translate(TranslationRequest request) {
        Map<String, String> dictionary = DICTIONARIES.getOrDefault(
                I18nLocaleUtils.toLocaleCode(request.target()), Map.of());
        Map<String, String> translations = new LinkedHashMap<>();
        for (String text : request.texts()) {
            String translated = dictionary.get(text);
            if (translated != null) {
                translations.put(DigestUtil.sha256Hex(text), translated);
            }
        }
        return new TranslationResult(translations);
    }
}
