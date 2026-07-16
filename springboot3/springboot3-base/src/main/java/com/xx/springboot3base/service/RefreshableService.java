package com.xx.springboot3base.service;

import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Service;

@RefreshScope
@Service
public class RefreshableService {
    public String getMessage() {
        return "Hello, World!";
    }
}
