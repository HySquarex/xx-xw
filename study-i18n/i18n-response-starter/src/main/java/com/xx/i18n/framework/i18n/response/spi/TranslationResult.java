package com.xx.i18n.framework.i18n.response.spi;

import java.util.Map;

/**
 * 批量翻译结果。
 *
 * @param translations 原文 SHA-256 小写十六进制值到译文的映射，允许只包含部分译文
 */
public record TranslationResult(Map<String, String> translations) {
}
