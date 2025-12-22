package com.xx.config;

import co.elastic.clients.json.JsonpMapper;
import co.elastic.clients.json.JsonpSerializable;
import co.elastic.clients.json.JsonpUtils;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.Endpoint;
import co.elastic.clients.transport.TransportOptions;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;

import javax.annotation.Nullable;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.CompletableFuture;

/**
 * 通过这个类实现的打印日志的功能可能会有问题，也可能会有版本兼容问题，更推荐使用log直接打印searchRequest
 * Elasticsearch 请求/响应日志包装器（Transport 层）
 *
 * 功能：
 * - 拦截所有发往 Elasticsearch 的请求和响应
 * - 自动打印 HTTP 方法（GET/POST 等）和完整路径（如 /my-index/_search）
 * - 格式化输出 JSON 内容，便于调试
 *
 * 兼容性：
 * - 支持 Elasticsearch Java Client 所有 8.x 版本（8.0 ~ 8.19+）
 *   - 8.10 及以上：使用官方提供的 endpoint.method() 和 endpoint.requestUrl() 方法（推荐方式）
 *   - 8.0 ~ 8.9：通过反射读取 endpoint 类中的静态字段 METHOD 和 ENDPOINT（向后兼容）
 * - 即使两种方式都失败，也会安全降级为 [UNKNOWN] /<unknown>，不会中断程序
 *
 * 使用方式：
 *   RestClient restClient = RestClient.builder(new HttpHost("localhost", 9200)).build();
 *   ElasticsearchTransport transport = new RestClientTransport(restClient, new JacksonJsonpMapper());
 *   ElasticsearchClient client = new ElasticsearchClient(new LoggingTransport(transport));
 */
public class LoggingTransport implements ElasticsearchTransport {

    // 被代理的真实 Transport（通常是 RestClientTransport）
    private final ElasticsearchTransport delegate;

    // 用于 JSON 格式化的 Jackson 工具（独立于 ES 内置的 JsonpMapper）
    private static final ObjectMapper jacksonMapper = new ObjectMapper();
    private static final ObjectWriter prettyPrinter = jacksonMapper.writerWithDefaultPrettyPrinter();

    /**
     * 构造函数：包装一个现有的 ElasticsearchTransport
     * @param delegate 实际执行网络请求的 Transport（必须是 ElasticsearchTransport 类型）
     */
    public LoggingTransport(ElasticsearchTransport delegate) {
        this.delegate = delegate;
    }

    // ================================
    // 同步请求拦截
    // ================================
    @Override
    public <RequestT, ResponseT, ErrorT> ResponseT performRequest(
            RequestT request,
            Endpoint<RequestT, ResponseT, ErrorT> endpoint,
            @Nullable TransportOptions options) throws IOException {

        // 如果请求体实现了 JsonpSerializable（绝大多数 ES 请求都实现），则记录日志
        if (request instanceof JsonpSerializable) {
            logRequest((JsonpSerializable) request, endpoint);
        }

        // 执行真实请求
        ResponseT response = delegate.performRequest(request, endpoint, options);

        // 如果响应体可序列化，也记录日志
        if (response instanceof JsonpSerializable) {
            logResponse((JsonpSerializable) response);
        }

        return response;
    }

    // ================================
    // 异步请求拦截
    // ================================
    @Override
    public <RequestT, ResponseT, ErrorT> CompletableFuture<ResponseT> performRequestAsync(
            RequestT request,
            Endpoint<RequestT, ResponseT, ErrorT> endpoint,
            @Nullable TransportOptions options) {

        if (request instanceof JsonpSerializable) {
            logRequest((JsonpSerializable) request, endpoint);
        }

        // 异步执行，并在结果返回后记录响应
        return delegate.performRequestAsync(request, endpoint, options)
                .thenApply(response -> {
                    if (response instanceof JsonpSerializable) {
                        logResponse((JsonpSerializable) response);
                    }
                    return response;
                });
    }

    // ================================
    // 透传其他 Transport 方法
    // ================================
    @Override
    public JsonpMapper jsonpMapper() {
        return delegate.jsonpMapper();
    }

    @Override
    public TransportOptions options() {
        return delegate.options();
    }

    @Override
    public void close() throws IOException {
        delegate.close();
    }

    // ================================
    // 核心：记录请求日志（含方法 + 路径）
    // ================================
    /**
     * 记录请求日志，智能提取 HTTP 方法和 URL 路径
     *
     * 策略：
     * 1. 优先尝试调用 endpoint.method(request) 和 endpoint.requestUrl(request)
     *    - 这是 8.10+ 官方支持的方式，最可靠，能自动拼出完整路径（含 index/id）
     * 2. 如果失败（如 NoSuchMethodException），说明是 8.0~8.9，回退到反射读取静态字段
     *    - 读取 endpoint 类中的 public static final String METHOD 和 ENDPOINT
     *    - 然后手动替换路径模板中的 {index}、{id} 等变量（基于请求 JSON 内容）
     * 3. 如果全部失败，使用默认值，避免崩溃
     *
     * @param request 可序列化的请求对象
     * @param endpoint 请求对应的 endpoint 元数据
     */
    @SuppressWarnings("unchecked")
    private void logRequest(JsonpSerializable request, Endpoint<?, ?, ?> endpoint) {
        try {
            // 将请求对象转为 JSON 字符串（用于后续解析和打印）
            StringBuilder jsonSb = new StringBuilder();
            JsonpUtils.toString(request, jsonSb);
            String json = jsonSb.toString();

            // 默认值（兜底）
            String method = "UNKNOWN";
            String url = "/<unknown>";

            // -----------------------------
            // 尝试方式 1：调用官方方法（8.10+）
            // -----------------------------
            try {
                // 通过反射获取 method(Object) 和 requestUrl(Object) 方法
                // 注意：虽然泛型擦除，但运行时参数类型匹配即可
                Method methodMethod = endpoint.getClass().getMethod("method", Object.class);
                Method urlMethod = endpoint.getClass().getMethod("requestUrl", Object.class);

                // 调用方法，传入 request 对象
                method = (String) methodMethod.invoke(endpoint, request);
                url = (String) urlMethod.invoke(endpoint, request);
            } catch (Exception e1) {
                // -----------------------------
                // 方式 1 失败 → 尝试方式 2：反射静态字段（8.0~8.9）
                // -----------------------------
                try {
                    // 从 endpoint 类中读取 public static final String ENDPOINT 和 METHOD
                    String pathTemplate = extractStaticField(endpoint, "ENDPOINT", "/<unknown>");
                    method = extractStaticField(endpoint, "METHOD", "UNKNOWN");

                    // 基于请求 JSON 内容，简单替换路径变量（如 {index} → "my-index"）
                    url = resolvePath(pathTemplate, json);
                } catch (Exception e2) {
                    // 两种方式都失败，保留默认值，不抛异常
                }
            }

            // 打印最终结果
            System.out.println("🔍 [" + method + "] " + url);
            System.out.println(prettyPrint(json));
        } catch (Exception e) {
            System.err.println("⚠️ 记录 ES 请求失败: " + e.getMessage());
        }
    }

    /**
     * 记录响应日志（仅格式化 JSON）
     */
    private void logResponse(JsonpSerializable response) {
        try {
            StringBuilder sb = new StringBuilder();
            JsonpUtils.toString(response, sb);
            System.out.println("✅ ES 响应内容:\n" + prettyPrint(sb.toString()));
        } catch (Exception e) {
            System.err.println("⚠️ 记录 ES 响应失败: " + e.getMessage());
        }
    }

    /**
     * 通过反射读取 endpoint 类中的 public static final String 字段
     * 例如：SearchRequest.ENDPOINT 中的 "ENDPOINT" 字段
     *
     * @param endpoint endpoint 实例
     * @param fieldName 字段名（如 "METHOD", "ENDPOINT"）
     * @param defaultValue 默认值（字段不存在时返回）
     * @return 字段值或默认值
     */
    private String extractStaticField(Object endpoint, String fieldName, String defaultValue) {
        try {
            // 使用 getField（不是 getDeclaredField），因为字段是 public 的
            Field field = endpoint.getClass().getField(fieldName);
            return (String) field.get(null); // 静态字段，owner 为 null
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * 将路径模板中的占位符（如 {index}, {id}）替换为实际值
     *
     * 实现逻辑：
     * - 解析请求 JSON
     * - 如果包含 "index" 字段且为字符串，则替换 {index}
     * - 如果包含 "indices" 数组，则拼接成 "a,b,c" 替换 {index}
     * - 如果包含 "id" 字段且为字符串，则替换 {id}
     *
     * 注意：这是一个简化实现，仅覆盖常见场景。如需更完整支持，
     *       可针对不同请求类型（SearchRequest, GetRequest 等）做特判。
     *
     * @param template 路径模板，如 "/{index}/_doc/{id}"
     * @param json 请求的 JSON 字符串
     * @return 替换后的路径，如 "/my-index/_doc/123"
     */
    private String resolvePath(String template, String json) {
        if (!template.contains("{")) {
            return template; // 无占位符，直接返回
        }
        try {
            JsonNode root = jacksonMapper.readTree(json);
            String path = template;

            // 替换 {index}
            if (root.has("index") && root.get("index").isTextual()) {
                path = path.replace("{index}", root.get("index").asText());
            } else if (root.has("indices") && root.get("indices").isArray()) {
                StringBuilder indices = new StringBuilder();
                for (JsonNode node : root.get("indices")) {
                    if (node.isTextual()) {
                        if (indices.length() > 0) indices.append(",");
                        indices.append(node.asText());
                    }
                }
                path = path.replace("{index}", indices.toString());
            }

            // 替换 {id}
            if (root.has("id") && root.get("id").isTextual()) {
                path = path.replace("{id}", root.get("id").asText());
            }

            return path;
        } catch (Exception e) {
            // 解析失败时返回原始模板，避免中断
            return template;
        }
    }

    /**
     * 将 JSON 字符串格式化为美观的多行形式
     *
     * @param json 原始 JSON 字符串
     * @return 格式化后的字符串，或原字符串（如果解析失败）
     */
    private String prettyPrint(String json) {
        if (json == null || json.trim().isEmpty()) {
            return json;
        }
        try {
            // 先解析为通用 Object，再格式化输出
            Object obj = jacksonMapper.readValue(json, Object.class);
            return prettyPrinter.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            // 如果不是合法 JSON，原样返回（比如某些响应可能是纯文本）
            return json;
        }
    }
}