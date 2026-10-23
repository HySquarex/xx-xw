package com.xx.i18n.translation.spi;

import java.util.Collection;
import java.util.Map;

/**
 * 机器翻译供应商接口，沿用原项目“原文到译文”的返回约定。
 */
public interface TranslationProvider {
    /**
     * 翻译未命中的原文；失败项省略，由上层保留已有结果。
     *
     * @param texts 去重后的待译原文
     * @param source 源语言码
     * @param target 目标语言码
     * @param scene 业务场景，仅用于中心隔离及日志
     * @return 原文到成功译文的映射
     */
    Map<String, String> translateBatch(Collection<String> texts, String source, String target, String scene);
}
