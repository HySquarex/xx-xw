package com.xx.i18n.framework.i18n.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

/**
 * 统一记录示例 HTTP 请求和响应正文；不输出请求头中的访问密钥。
 */
@Slf4j
public class RequestResponseLogFilter extends OncePerRequestFilter {

    /**
     * 处理当前 HTTP 请求并在结束时完成清理。
     *
     * @param request 请求参数
     * @param response 响应对象
     * @param chain 过滤器调用链
     * @throws ServletException 请求处理、转换或外部调用失败时抛出
     * @throws IOException 请求处理、转换或外部调用失败时抛出
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        ContentCachingRequestWrapper input = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper output = new ContentCachingResponseWrapper(response);
        log.info("HTTP start method={} path={} query={}", request.getMethod(), request.getRequestURI(), request.getQueryString());
        try {
            chain.doFilter(input, output);
        } finally {
            log.info("HTTP complete path={} request={} status={} response={}", request.getRequestURI(), new String(input.getContentAsByteArray(), StandardCharsets.UTF_8), output.getStatus(), new String(output.getContentAsByteArray(), StandardCharsets.UTF_8));
            output.copyBodyToResponse();
        }
    }
}
