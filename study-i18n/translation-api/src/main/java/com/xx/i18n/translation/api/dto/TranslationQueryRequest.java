package com.xx.i18n.translation.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;

/**
 * 批量查询或生成同一语言方向和场景下的译文。
 *
 * @param texts 原文列表，允许重复，空白或 null 元素由边界校验拒绝
 * @param source 源语言
 * @param target 目标语言
 * @param scene 固定业务场景
 */
public record TranslationQueryRequest(
        @NotEmpty(message = "{validation.translation.texts}")
        List<@NotBlank(message = "{validation.translation.text}") String> texts,
        @NotNull(message = "{validation.translation.language.required}")
        @Pattern(regexp = "zh_CN|en_US|zh_TW", message = "{validation.translation.language.supported}")
        String source,
        @NotNull(message = "{validation.translation.language.required}")
        @Pattern(regexp = "zh_CN|en_US|zh_TW", message = "{validation.translation.language.supported}")
        String target,
        @NotBlank(message = "{validation.translation.scene}")
        String scene) {
}
