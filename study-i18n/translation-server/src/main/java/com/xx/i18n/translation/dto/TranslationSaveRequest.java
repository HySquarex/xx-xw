package com.xx.i18n.translation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 人工录入或更新一条译文；语言码按统一协议使用下划线形式。
 *
 * @param text 原文，按原样计算哈希，不自动去除空格
 * @param source 源语言
 * @param target 目标语言
 * @param scene 固定业务场景
 * @param translation 人工译文
 */
public record TranslationSaveRequest(
        @NotBlank(message = "{validation.translation.text}") String text,
        @NotNull(message = "{validation.translation.language.required}")
        @Pattern(regexp = "zh_CN|en_US|zh_TW", message = "{validation.translation.language.supported}") String source,
        @NotNull(message = "{validation.translation.language.required}")
        @Pattern(regexp = "zh_CN|en_US|zh_TW", message = "{validation.translation.language.supported}") String target,
        @NotBlank(message = "{validation.translation.scene}") String scene,
        @NotBlank(message = "{validation.translation.value}") String translation) {
}
