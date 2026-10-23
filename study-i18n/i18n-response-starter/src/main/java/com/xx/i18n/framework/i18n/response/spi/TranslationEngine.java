package com.xx.i18n.framework.i18n.response.spi;

/**
 * V2 翻译引擎扩展点，响应处理层不关心译文来自词典还是远程服务。
 */
public interface TranslationEngine {

    /**
     * 批量翻译文本；缺失译文不放入结果，由调用方保留原文。
     *
     * @param request 原文集合、源语言、目标语言和业务场景
     * @return 原文 SHA-256 小写十六进制值到译文的映射
     */
    TranslationResult translate(TranslationRequest request);
}
