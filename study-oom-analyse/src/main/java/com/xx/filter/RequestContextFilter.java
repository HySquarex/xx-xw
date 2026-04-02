package com.xx.filter;

import com.xx.context.RequestContext;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;

import java.io.IOException;

@WebFilter(filterName = "simpleFilter", urlPatterns = "/*")
public class RequestContextFilter implements Filter {


    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        RequestContext.setContext();
        chain.doFilter(request, response);
    }
}
