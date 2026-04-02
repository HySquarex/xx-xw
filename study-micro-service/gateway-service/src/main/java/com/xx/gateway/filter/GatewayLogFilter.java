package com.xx.gateway.filter;

import com.xx.gateway.config.GatewayLogProperties;
import io.netty.buffer.ByteBufAllocator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.core.io.buffer.NettyDataBufferFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * 网关请求日志过滤器（最终完美版）
 * 支持：请求体 + 响应体 + 转发后真实路由URL
 * 修复：响应为空、流丢失、日志不完整
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GatewayLogFilter implements GlobalFilter, Ordered {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final String LOG_REQUEST_ID = "X-Request-ID";
    private static final NettyDataBufferFactory BUFFER_FACTORY = new NettyDataBufferFactory(ByteBufAllocator.DEFAULT);

    private final GatewayLogProperties logProperties;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!logProperties.isEnabled()) {
            return chain.filter(exchange);
        }

        ServerHttpRequest request = exchange.getRequest();
        ServerHttpResponse response = exchange.getResponse();
        String requestId = getOrCreateRequestId(request);
        long startTime = System.currentTimeMillis();

        // 基础请求日志
        printBaseRequestLog(request, requestId);

        // 非详细日志直接放行
        if (!logProperties.isDetailEnabled()) {
            return chain.filter(exchange)
                    .then(Mono.fromRunnable(() -> {
                        String routedUrl = getRoutedUrl(exchange);
                        printBaseResponseLog(exchange, response, requestId, startTime, routedUrl);
                    }));
        }

        // 详细日志：包装请求 + 包装响应
        return readRequestBody(request)
                .flatMap(requestBody -> {
                    // 打印请求体
                    printDetailRequestLog(requestId, request, requestBody);

                    // 包装请求（解决流只能读一次）
                    ServerHttpRequest wrappedRequest = new ServerHttpRequestDecorator(request) {
                        @Override
                        public Flux<DataBuffer> getBody() {
                            byte[] bytes = requestBody.getBytes(StandardCharsets.UTF_8);
                            return bytes.length == 0 ? Flux.empty() : Flux.just(BUFFER_FACTORY.wrap(bytes));
                        }
                    };

                    // 包装响应（安全读取，不破坏原始响应）
                    ServerHttpResponse wrappedResponse = new ServerHttpResponseDecorator(response) {
                        @Override
                        public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                            HttpHeaders headers = getHeaders();
                            String contentType = headers.getFirst(HttpHeaders.CONTENT_TYPE);

                            // 非JSON直接放行，不读取body，避免破坏响应
                            if (contentType == null || !contentType.contains(MediaType.APPLICATION_JSON_VALUE)) {
                                return super.writeWith(body);
                            }

                            // 安全读取响应体 + 日志 + 重新写出
                            return DataBufferUtils.join(Flux.from(body))
                                    .flatMap(buffer -> {
                                        try {
                                            // 读取响应内容
                                            byte[] bytes = new byte[buffer.readableByteCount()];
                                            buffer.read(bytes);
                                            String responseBody = new String(bytes, StandardCharsets.UTF_8);

                                            // 获取转发后的真实URL
                                            String routedUrl = getRoutedUrl(exchange);
                                            long duration = System.currentTimeMillis() - startTime;

                                            // 打印完整详细日志（包含转发URL）
                                            printDetailResponseLog(requestId, response, duration, responseBody, routedUrl);

                                            // 重新写出原始数据
                                            return super.writeWith(Flux.just(BUFFER_FACTORY.wrap(bytes)));
                                        } finally {
                                            DataBufferUtils.release(buffer);
                                        }
                                    });
                        }
                    };

                    // 执行过滤链
                    return chain.filter(exchange.mutate()
                            .request(wrappedRequest)
                            .response(wrappedResponse)
                            .build());
                });
    }

    // ====================== 日志方法 ======================
    private void printBaseRequestLog(ServerHttpRequest request, String requestId) {
        log.info("========== [网关请求开始 - {}] ==========", requestId);
        log.info("请求时间：{}", LocalDateTime.now().format(FORMATTER));
        log.info("请求：{} {}", request.getMethod(), request.getURI());
        if (logProperties.isLogQueryParams()) {
            log.info("请求参数：{}", request.getQueryParams().isEmpty() ? "无" : request.getQueryParams());
        }
        if (logProperties.isLogHeaders()) {
            log.info("请求头：{}", getRequestHeaders(request));
        }
    }

    private void printDetailRequestLog(String requestId, ServerHttpRequest request, String requestBody) {
        String contentType = request.getHeaders().getFirst(HttpHeaders.CONTENT_TYPE);
        if (contentType != null && contentType.contains(MediaType.APPLICATION_JSON_VALUE)) {
            log.info("请求体：{}", truncate(requestBody, logProperties.getMaxBodyLength()));
        }
    }

    private void printBaseResponseLog(ServerWebExchange exchange, ServerHttpResponse response, String requestId, long startTime, String routedUrl) {
        log.info("路由转发地址：{}", routedUrl);
        log.info("响应状态：{}", response.getStatusCode());
        log.info("总耗时：{} ms", System.currentTimeMillis() - startTime);
        log.info("========== [请求结束 - {}] ==========", requestId);
    }

    /**
     * 详细响应日志（包含 转发后的URL）
     */
    private void printDetailResponseLog(String requestId, ServerHttpResponse response, long duration, String responseBody, String routedUrl) {
        log.info("========== [网关响应 - {}] ==========", requestId);
        log.info("路由转发地址：{}", routedUrl);
        log.info("响应状态：{}", response.getStatusCode());
        log.info("响应体：{}", truncate(responseBody, logProperties.getMaxBodyLength()));
        log.info("总耗时：{} ms", duration);
        log.info("========== [日志结束 - {}] ==========", requestId);
    }

    // ====================== 工具方法 ======================
    private Mono<String> readRequestBody(ServerHttpRequest request) {
        return DataBufferUtils.join(request.getBody())
                .map(buffer -> {
                    try {
                        byte[] bytes = new byte[buffer.readableByteCount()];
                        buffer.read(bytes);
                        return new String(bytes, StandardCharsets.UTF_8);
                    } finally {
                        DataBufferUtils.release(buffer);
                    }
                })
                .defaultIfEmpty("")
                .onErrorResume(e -> {
                    log.error("读取请求体异常", e);
                    return Mono.just("");
                });
    }

    private String getOrCreateRequestId(ServerHttpRequest request) {
        String requestId = request.getHeaders().getFirst(LOG_REQUEST_ID);
        return Objects.nonNull(requestId) ? requestId : System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    /**
     * 获取网关转发后的真实路由URL（最标准写法）
     */
    private String getRoutedUrl(ServerWebExchange exchange) {
        URI uri = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);
        return Objects.nonNull(uri) ? uri.toString() : "未获取到转发地址";
    }

    private String truncate(String str, int max) {
        if (str == null || str.length() <= max) return str;
        return str.substring(0, max) + "...(已截断)";
    }

    private String getRequestHeaders(ServerHttpRequest request) {
        StringBuilder sb = new StringBuilder();
        HttpHeaders headers = request.getHeaders();
        headers.forEach((name, values) ->sb.append(name).append(" = ").append( values).append("\r\n"));
        return sb.toString();
    }

    @Override
    public int getOrder() {
        return -100;
    }
}