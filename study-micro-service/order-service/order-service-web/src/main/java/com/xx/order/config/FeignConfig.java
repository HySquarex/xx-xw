package com.xx.order.config;

import com.xx.micro.common.feign.CustomBusinessDecoder;
import feign.codec.Decoder;
import org.springframework.boot.autoconfigure.http.HttpMessageConverters;
import org.springframework.cloud.openfeign.support.SpringDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignConfig {
    @Bean
    public Decoder feignDecoder() {
        // 创建 Spring 默认的解码器（支持 Jackson/Gson 等）
        Decoder springDecoder = new SpringDecoder(() -> new HttpMessageConverters());

        // 包装成我们的自定义解码器
        return new CustomBusinessDecoder(springDecoder);
    }
}