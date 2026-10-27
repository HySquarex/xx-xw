package com.xx.i18n.translation.service;

import cn.hutool.crypto.digest.DigestUtil;
import com.xx.i18n.translation.api.dto.TranslationQueryRequest;
import com.xx.i18n.translation.api.dto.TranslationQueryResponse;
import com.xx.i18n.translation.dto.TranslationSaveRequest;
import com.xx.i18n.translation.store.InMemoryTranslationStore;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 组织人工译文写入与批量查询；输入约束由 HTTP 边界校验。
 * 完整请求和响应由 starter 的统一 HTTP 日志覆盖，这里记录关键处理结果。
 */
@Slf4j
@Service
public class TranslationService {

    private final InMemoryTranslationStore store;

    /**
     * 创建译文服务。
     *
     * @param store 当前阶段的译文存储
     */
    public TranslationService(InMemoryTranslationStore store) {
        this.store = store;
    }

    /**
     * 按语言、场景和原文哈希录入或更新人工译文。
     *
     * @param request 已通过校验的录入内容
     * @return 本次保存的内容
     */
    public TranslationSaveRequest save(TranslationSaveRequest request) {
        String hash = DigestUtil.sha256Hex(request.text());
        String previous = store.put(request.source(), request.target(), request.scene(), hash, request.translation());
        log.info("Translation saved source={} target={} scene={} hash={} operation={}",
                request.source(), request.target(), request.scene(), hash, previous == null ? "create" : "update");
        return request;
    }

    /**
     * 去重查询已有译文，不生成缺失译文，也不跨语言或场景回退。
     *
     * @param request 已通过校验的批量查询条件
     * @return 已命中的原文哈希及译文映射
     */
    public TranslationQueryResponse query(TranslationQueryRequest request) {
        // 拿到需要翻译的文本
        var texts = new LinkedHashSet<>(request.texts());
        Map<String, String> translations = new LinkedHashMap<>();
        for (String text : texts) {
            // 计算sha256,然后从存储里面根据原语言和需要翻译的语言以及hash,去找对应的译文，如果找到了，就放到map中
            String hash = DigestUtil.sha256Hex(text);
            String translation = store.get(request.source(), request.target(), request.scene(), hash);
            if (translation != null) {
                translations.put(hash, translation);
            }
        }
        log.info("Translation query source={} target={} scene={} requested={} unique={} hits={} missing={}",
                request.source(), request.target(), request.scene(), request.texts().size(), texts.size(),
                translations.size(), texts.size() - translations.size());
        return new TranslationQueryResponse(translations);
    }
}
