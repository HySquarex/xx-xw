package com.xx.studydoris.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

/**
 * 统一记录本示例 GET 接口的入参、响应和耗时，业务层仅记录关键节点。
 */
@Slf4j
@Component
public class HttpLogFilter extends OncePerRequestFilter {

    /**
     * 允许容器生成错误正文时再次记录响应。
     *
     * @return false，错误分派也执行本过滤器
     */
    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    /**
     * 记录请求入口与完整 JSON 响应，并将缓存正文写回客户端。
     *
     * @param request HTTP 请求，所有业务入参均位于路径和查询字符串
     * @param response HTTP 响应
     * @param chain 后续过滤器链
     * @throws ServletException 下游请求处理失败
     * @throws IOException 响应读写失败
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        long start = System.nanoTime();
        ContentCachingResponseWrapper output = new ContentCachingResponseWrapper(response);
        boolean errorDispatch = request.getDispatcherType() == DispatcherType.ERROR;
        if (!errorDispatch) {
            log.info("HTTP request method={} path={} query={}", request.getMethod(),
                    request.getRequestURI(), request.getQueryString());
        }
        boolean completed = false;
        try {
            chain.doFilter(request, output);
            completed = true;
        } finally {
            byte[] body = output.getContentAsByteArray();
            // sendError 的正文由后续 ERROR 分派生成，此时避免记录尚未完成的响应。
            if (completed && (output.getStatus() < 400 || body.length > 0 || errorDispatch)) {
                Object originalPath = request.getAttribute("jakarta.servlet.error.request_uri");
                log.info("HTTP response path={} status={} elapsedMs={} body={}",
                        errorDispatch ? originalPath : request.getRequestURI(), output.getStatus(),
                        (System.nanoTime() - start) / 1_000_000.0,
                        new String(body, StandardCharsets.UTF_8));
            }
            output.copyBodyToResponse();
        }
    }
}
