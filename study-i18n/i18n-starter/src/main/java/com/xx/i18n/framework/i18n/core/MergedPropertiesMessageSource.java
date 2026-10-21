package com.xx.i18n.framework.i18n.core;

import org.springframework.context.support.AbstractMessageSource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class MergedPropertiesMessageSource extends AbstractMessageSource {

    private final PathMatchingResourcePatternResolver resourcePatternResolver = new PathMatchingResourcePatternResolver();

    private final Map<String, Properties> cache = new ConcurrentHashMap<>();

    private final List<String> basenames = new CopyOnWriteArrayList<>();

    /**
     * 添加需要跨模块加载的资源包前缀。
     *
     * @param basename basename
     */
    public void addBasename(String basename) {
        basenames.add(basename);
    }

    /**
     * 根据资源键解析带占位参数的文案模板。
     *
     * @param code 状态码或资源键
     * @param locale 语言区域
     * @return 处理得到的resolve code结果
     */
    @Override
    protected MessageFormat resolveCode(String code, Locale locale) {
        String message = resolveCodeWithoutArguments(code, locale);
        return message != null ? new MessageFormat(message, locale) : null;
    }

    /**
     * 解析不带参数的资源文案。
     *
     * @param code 状态码或资源键
     * @param locale 语言区域
     * @return 处理得到的resolve code without arguments结果
     */
    @Override
    protected String resolveCodeWithoutArguments(String code, Locale locale) {
        Properties properties = getMergedProperties(locale);
        return properties.getProperty(code);
    }

    /**
     * 读取并缓存当前语言的跨模块文案资源。
     *
     * @param locale 语言区域
     * @return 合并后的当前语言文案
     */
    private Properties getMergedProperties(Locale locale) {
        String localeCode = I18nLocaleUtils.toLocaleCode(locale);
        return cache.computeIfAbsent(localeCode, key -> {
            Properties merged = new Properties();
            loadMergedProperties(merged, localeCode);
            return merged;
        });
    }

    /**
     * 加载并合并当前语言的所有资源包。
     *
     * @param merged merged
     * @param localeCode 规范语言码
     */
    private void loadMergedProperties(Properties merged, String localeCode) {
        for (String basename : basenames) {
            loadInto(merged, basename + "_" + localeCode + ".properties");
        }
    }

    /**
     * 将匹配的 UTF-8 资源合并到目标属性集合。
     *
     * @param target 目标语言或写入目标
     * @param locationPattern location pattern
     */
    private void loadInto(Properties target, String locationPattern) {
        try {
            Resource[] resources = resourcePatternResolver.getResources(locationPattern);
            for (Resource resource : resources) {
                Properties properties = new Properties();
                try (InputStreamReader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
                    properties.load(reader);
                }
                target.putAll(properties);
            }
        } catch (IOException ignored) {
            // ignore and fallback in resolver
        }
    }
}
