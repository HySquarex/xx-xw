package com.xx.i18n.translation.provider;

import cn.hutool.crypto.digest.DigestUtil;
import com.aliyun.alimt20181012.Client;
import com.aliyun.alimt20181012.models.TranslateGeneralRequest;
import com.aliyun.alimt20181012.models.TranslateGeneralResponse;
import com.aliyun.teaopenapi.models.Config;
import com.aliyun.teautil.models.RuntimeOptions;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xx.i18n.translation.config.AliyunTranslationProperties;
import com.xx.i18n.translation.spi.TranslationProvider;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 使用原项目的阿里云 SDK 和 TranslateGeneral API，按中心实际采用的单条路径调用。
 */
@Slf4j
@Component
public class AliyunTranslationProvider implements TranslationProvider {
    private final AliyunTranslationProperties properties;
    private final ObjectMapper mapper;
    private volatile Client client;

    /**
     * 创建真实供应商适配器，客户端在首次调用时初始化。
     *
     * @param properties 供应商配置
     * @param mapper 第三方请求和响应的日志 JSON 序列化器
     */
    public AliyunTranslationProvider(AliyunTranslationProperties properties, ObjectMapper mapper) {
        this.properties = properties;
        this.mapper = mapper;
    }

    /**
     * 逐条调用通用翻译 API，保留已成功的部分结果。
     *
     * @param texts 去重后的待译原文
     * @param source 源语言码
     * @param target 目标语言码
     * @param scene 中心业务场景，不传给供应商的 Scene 参数
     * @return 原文到成功译文的映射
     */
    @Override
    public Map<String, String> translateBatch(Collection<String> texts, String source, String target, String scene) {
        Map<String, String> translations = new LinkedHashMap<>();
        // 判断是否启用阿里云翻译
        if (!properties.isEnabled()) {
            log.warn("Aliyun translation disabled, missing={} scene={}", texts.size(), scene);
            return translations;
        }
        // 将系统语言转化成调用供应商接口需要的语言
        String sourceCode = vendorCode(source);
        String targetCode = vendorCode(target);
        // shortcut: 当前逐条同步翻译，接入批量业务流量时再增加总耗时预算和受限并发。
        for (String text : texts) {
            if (Thread.currentThread().isInterrupted()) {
                break;
            }
            // 阿里云单条 SourceText 上限为 Java String.length() 5000，超长文本交由调用方保留原文。
            if (text.length() > 5000) {
                log.warn("Aliyun text too long, hash={} length={}", DigestUtil.sha256Hex(text), text.length());
                continue;
            }
            try {
                // 真正调用阿里云翻译的入口方法，一段文本一段文本的调用
                String translated = translateOne(text, sourceCode, targetCode, scene);
                // 拿到译文之后，放到缓存中
                if (translated != null) {
                    translations.put(text, translated);
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                log.warn("Aliyun translation interrupted, completed={}", translations.size());
                break;
            }
        }
        return translations;
    }

    /**
     * 在有限次数内重试单条翻译，禁止 SDK 叠加自动重试。
     *
     * @param text 原文
     * @param sourceCode 阿里云源语言码
     * @param targetCode 阿里云目标语言码
     * @param scene 仅用于日志的中心场景
     * @return 有效译文，所有尝试失败时为 null
     * @throws InterruptedException 等待重试时任务被中断
     */
    private String translateOne(String text, String sourceCode, String targetCode, String scene)
            throws InterruptedException {
        // 构建aliyun入参请求
        TranslateGeneralRequest request = new TranslateGeneralRequest().setSourceText(text)
                .setSourceLanguage(sourceCode).setTargetLanguage(targetCode)
                .setFormatType("text").setScene("general");
        // 重试次数
        for (int attempt = 1; attempt <= properties.getMaxAttempts(); attempt++) {
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException("Translation interrupted");
            }
            try {
                log.info("Aliyun request scene={} attempt={} body={}", scene, attempt, mapper.writeValueAsString(request));
                // 运行时参数
                RuntimeOptions runtime = new RuntimeOptions().setAutoretry(false).setMaxAttempts(1)
                        .setConnectTimeout(properties.getConnectTimeoutMillis()).setReadTimeout(properties.getReadTimeoutMillis());
                // 获取翻译对应的client，然后调用sdk能力进行翻译
                TranslateGeneralResponse response = obtainClient().translateGeneralWithOptions(request, runtime);
                log.info("Aliyun response status={} body={}", response == null ? null : response.getStatusCode(),
                        mapper.writeValueAsString(response == null ? null : response.getBody()));
                // 判断是否响应成功，响应成功返回解析译文
                if (response != null && Integer.valueOf(200).equals(response.getStatusCode())
                        && response.getBody() != null && Integer.valueOf(200).equals(response.getBody().getCode())
                        && response.getBody().getData() != null) {
                    String translated = response.getBody().getData().getTranslated();
                    if (translated != null && !translated.isBlank()) {
                        return translated;
                    }
                }
            } catch (InterruptedException exception) {
                // 线程中断，直接抛出
                throw exception;
            } catch (Exception exception) {
                // 其他异常，捕获后不进行特殊的处理，后续进行充重试
                // SDK 异常文本可能携带签名请求信息，记录类型而不输出凭据或完整异常消息。
                log.warn("Aliyun call failed scene={} hash={} attempt={} type={}", scene,
                        DigestUtil.sha256Hex(text), attempt, exception.getClass().getSimpleName());
            }
            // 休眠后重试
            if (attempt < properties.getMaxAttempts()) {
                Thread.sleep(properties.getRetryIntervalMillis() * attempt);
            }
        }
        log.warn("Aliyun translation unavailable, hash={} target={}", DigestUtil.sha256Hex(text), targetCode);
        return null;
    }

    /**
     * 延迟创建线程间共享的 SDK 客户端。
     *
     * @return 使用 HTTPS 和配置凭据的阿里云客户端
     * @throws Exception SDK 配置初始化失败
     */
    private Client obtainClient() throws Exception {
        if (client == null) {
            synchronized (this) {
                if (client == null) {
                    client = new Client(new Config().setAccessKeyId(properties.getAccessKeyId())
                            .setAccessKeySecret(properties.getAccessKeySecret()).setEndpoint(properties.getEndpoint())
                            .setProtocol("HTTPS"));
                }
            }
        }
        return client;
    }

    /**
     * 将项目语言码映射为供应商代码。
     *
     * @param language 已通过接口校验的语言码
     * @return 阿里云语言代码
     */
    private String vendorCode(String language) {
        return switch (language) {
            case "zh_CN" -> "zh";
            case "zh_TW" -> "zh-tw";
            case "en_US" -> "en";
            default -> throw new IllegalArgumentException("Unsupported translation language: " + language);
        };
    }
}
