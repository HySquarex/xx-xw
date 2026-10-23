package com.xx.i18n.translation.api.dto;

import java.util.Map;

/**
 * 批量译文结果；缺失的译文不放入映射，由调用方保留原文。
 *
 * @param translations 原文 SHA-256 小写十六进制值到译文的映射
 */
public record TranslationQueryResponse(Map<String, String> translations) {
}
