package com.xx.i18n.framework.i18n.response.spi;

import java.util.List;
import java.util.Locale;

/**
 * 批量翻译请求，沿用原项目 V2 的源语言、目标语言与场景语义。
 *
 * @param texts 去重后的待译原文
 * @param source 原文语言
 * @param target 目标语言
 * @param scene 业务场景
 */
public record TranslationRequest(List<String> texts, Locale source, Locale target, String scene) {
}
