package com.study.esnotes.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestLogFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RequestLogFilter.class);

    /**
     * 统一记录 API 请求和响应，认证请求不记录秘密。
     *
     * @param request 请求
     * @param response 响应
     * @param chain 后续过滤器
     * @throws ServletException 请求处理失败
     * @throws IOException 读写失败
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!request.getRequestURI().startsWith("/api/")) {
            chain.doFilter(request, response);
            return;
        }
        var cachedRequest = new ContentCachingRequestWrapper(request);
        var cachedResponse = new ContentCachingResponseWrapper(response);
        boolean authentication = request.getRequestURI().startsWith("/api/auth/");
        log.info("请求开始 method={} path={} query={}", request.getMethod(), request.getRequestURI(),
                authentication ? "[认证参数不记录]" : request.getQueryString());
        try {
            chain.doFilter(cachedRequest, cachedResponse);
        } finally {
            String input = authentication ? "[认证内容不记录]"
                    : new String(cachedRequest.getContentAsByteArray(), StandardCharsets.UTF_8);
            String output = authentication ? "[认证内容不记录]"
                    : new String(cachedResponse.getContentAsByteArray(), StandardCharsets.UTF_8);
            log.info("请求完成 method={} path={} input={} status={} response={}",
                    request.getMethod(), request.getRequestURI(), input, cachedResponse.getStatus(), output);
            cachedResponse.copyBodyToResponse();
        }
    }
}
