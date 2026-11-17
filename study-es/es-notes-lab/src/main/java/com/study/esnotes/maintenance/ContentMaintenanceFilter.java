package com.study.esnotes.maintenance;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.study.esnotes.common.ApiException;
import com.study.esnotes.common.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.locks.Lock;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class ContentMaintenanceFilter extends OncePerRequestFilter {
    private final IndexMaintenanceService maintenance;
    private final ObjectMapper json;

    /**
     * 创建内容停写过滤器。
     *
     * @param maintenance 维护状态及锁
     * @param json 统一响应序列化器
     */
    public ContentMaintenanceFilter(IndexMaintenanceService maintenance, ObjectMapper json) {
        this.maintenance = maintenance;
        this.json = json;
    }

    /**
     * 在业务事务提交后才释放锁，维护开始时等待已进入的写请求完成。
     *
     * @param request HTTP 请求
     * @param response HTTP 响应
     * @param chain 后续处理
     * @throws ServletException 处理失败
     * @throws IOException 响应失败
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        boolean contentWrite = Set.of("POST", "PUT", "PATCH", "DELETE").contains(request.getMethod())
                && (path.equals("/api/notes") || path.startsWith("/api/notes/") || path.startsWith("/api/comments/"));
        if (!contentWrite) {
            chain.doFilter(request, response);
            return;
        }
        Lock lock = maintenance.contentLock();
        lock.lock();
        try {
            try {
                maintenance.requireAvailable();
            } catch (ApiException exception) {
                response.setStatus(exception.status().value());
                response.setContentType("application/json;charset=UTF-8");
                json.writeValue(response.getOutputStream(), new ApiResponse<>(exception.status().value(), exception.getMessage(), null));
                return;
            }
            chain.doFilter(request, response);
        } finally {
            lock.unlock();
        }
    }
}
