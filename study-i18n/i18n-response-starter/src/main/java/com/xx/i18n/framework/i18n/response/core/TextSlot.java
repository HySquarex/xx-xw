package com.xx.i18n.framework.i18n.response.core;

import java.util.function.Consumer;

/**
 * 响应 JSON 副本中一个待翻译文本及其回填位置。
 *
 * @param text 原文
 * @param writer 将译文写回 JSON 副本的操作
 */
public record TextSlot(String text, Consumer<String> writer) {
}
