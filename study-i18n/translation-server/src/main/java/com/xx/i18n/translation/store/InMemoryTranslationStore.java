package com.xx.i18n.translation.store;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * 保存当前进程内的人工译文和机器译文，使用复合键隔离语言与业务场景。
 */
@Component
public class InMemoryTranslationStore {

    // shortcut: 当前译文只保存在内存，进入持久化阶段时替换存储实现。
    private final Map<TranslationKey, String> translations = new ConcurrentHashMap<>();

    /**
     * 原子录入或覆盖指定键的译文。
     *
     * @param source 源语言
     * @param target 目标语言
     * @param scene 业务场景
     * @param textHash 原文 SHA-256
     * @param translation 人工译文
     * @return 原有译文，首次录入时返回 null
     */
    public String put(String source, String target, String scene, String textHash, String translation) {
        return translations.put(new TranslationKey(source, target, scene, textHash), translation);
    }

    /**
     * 机器译文仅在记录不存在时写入，不覆盖并发人工录入的内容。
     *
     * @param source 源语言
     * @param target 目标语言
     * @param scene 业务场景
     * @param textHash 原文 SHA-256
     * @param translation 机器译文
     * @return 已有译文，或本次成功写入的译文
     */
    public String putIfAbsent(String source, String target, String scene, String textHash, String translation) {
        String previous = translations.putIfAbsent(new TranslationKey(source, target, scene, textHash), translation);
        return previous == null ? translation : previous;
    }

    /**
     * 精确查找一个语言方向和场景下的译文。
     *
     * @param source 源语言
     * @param target 目标语言
     * @param scene 业务场景
     * @param textHash 原文 SHA-256
     * @return 已录入的译文，未命中时返回 null
     */
    public String get(String source, String target, String scene, String textHash) {
        return translations.get(new TranslationKey(source, target, scene, textHash));
    }

    /**
     * 译文的唯一标识，使用独立字段避免字符串拼接导致键冲突。
     *
     * @param source 源语言
     * @param target 目标语言
     * @param scene 业务场景
     * @param textHash 原文 SHA-256
     */
    private record TranslationKey(String source, String target, String scene, String textHash) {
    }
}
