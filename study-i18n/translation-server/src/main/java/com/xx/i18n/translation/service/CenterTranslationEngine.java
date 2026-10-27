package com.xx.i18n.translation.service;

import cn.hutool.crypto.digest.DigestUtil;
import com.xx.i18n.translation.api.dto.TranslationQueryRequest;
import com.xx.i18n.translation.api.dto.TranslationQueryResponse;
import com.xx.i18n.translation.spi.TranslationProvider;
import com.xx.i18n.translation.store.InMemoryTranslationStore;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 先查已录入译文，再翻译未命中项；失败不丢弃已经命中的结果。
 */
@Slf4j
@Service
public class CenterTranslationEngine {
    private final TranslationService service;
    private final InMemoryTranslationStore store;
    private final TranslationProvider provider;

    /**
     * 创建中心翻译引擎。
     *
     * @param service 已有译文查询服务
     * @param store 机器译文写回存储
     * @param provider 真实供应商适配器
     */
    public CenterTranslationEngine(TranslationService service, InMemoryTranslationStore store, TranslationProvider provider) {
        this.service = service;
        this.store = store;
        this.provider = provider;
    }

    /**
     * 合并已录入译文和本次成功生成的译文。
     *
     * @param request 已通过校验的文本、语言和场景
     * @return 原文哈希到可用译文的映射，失败项省略
     */
    public TranslationQueryResponse translate(TranslationQueryRequest request) {
        // 先从缓存中查一遍已经存在的译文数据
        Map<String, String> translations = new LinkedHashMap<>(service.query(request).translations());
        Map<String, String> missing = new LinkedHashMap<>();
        // 遍历需要翻译的文本
        for (String text : new LinkedHashSet<>(request.texts())) {
            // 计算hash
            String hash = DigestUtil.sha256Hex(text);
            // 如果已经在缓存中查找到了，不在执行，否则的话需要执行后续逻辑
            if (!translations.containsKey(hash)) {
                // 原文和译文语言一致的话不需要翻译
                if (request.source().equals(request.target())) {
                    translations.put(hash, text);
                } else {
                    // 否则添加到缺失列表中
                    missing.put(hash, text);
                }
            }
        }

        if (!missing.isEmpty()) {
            try {
                // 缺失列表不为空的时候，通过翻译提供商进行翻译
                Map<String, String> generated = provider.translateBatch(missing.values(), request.source(), request.target(), request.scene());
                // 遍历译文，放到缓存中，并加入到已经翻译的map中
                for (Map.Entry<String, String> entry : missing.entrySet()) {
                    String translated = generated.get(entry.getValue());
                    if (translated != null && !translated.isBlank()) {
                        // API 请求期间人工录入的译文优先，机器结果只填补仍不存在的记录。
                        String actual = store.putIfAbsent(request.source(), request.target(), request.scene(), entry.getKey(), translated);
                        translations.put(entry.getKey(), actual);
                    }
                }
            } catch (RuntimeException exception) {
                log.warn("Translation provider failed, retaining hits={} type={}", translations.size(), exception.getClass().getSimpleName());
            }
        }
        log.info("Translation completed source={} target={} scene={} requested={} providerTexts={} returned={}",
                request.source(), request.target(), request.scene(), request.texts().size(), missing.size(), translations.size());
        return new TranslationQueryResponse(translations);
    }
}
