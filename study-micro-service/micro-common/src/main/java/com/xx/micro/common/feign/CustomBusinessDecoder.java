package com.xx.micro.common.feign;

import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xx.micro.common.exception.BusinessException;
import feign.Response;
import feign.codec.DecodeException;
import feign.codec.Decoder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.support.SpringDecoder;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpStatusCodeException;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

@Slf4j
public class CustomBusinessDecoder implements Decoder {

    private final Decoder delegate;
    // 用于解析 JSON 的工具
    private final ObjectMapper objectMapper = new ObjectMapper();

    public CustomBusinessDecoder(Decoder delegate) {
        this.delegate = delegate;
    }

    @Override
    public Object decode(Response response, Type type) throws IOException {
        // 1. 先处理标准的 HTTP 错误（4xx, 5xx）
        if (response.status() >= 400) {
            log.error("CustomBusinessDecoder: HTTP 错误，status={}, reason={}", response.status(), response.reason());
            throw new DecodeException(response.status(), "HTTP Error: " + response.reason(), response.request());
        }

        // 2. 只有当 Content-Type 是 JSON 时，我们才去检查业务码
        // 防止去检查 HTML 或 二进制文件
        String contentType = response.headers().get("Content-Type") != null 
                ? Objects.requireNonNull(response.headers().get("Content-Type")).stream().findFirst().orElse("")
                : "";
        
        if (contentType.contains(MediaType.APPLICATION_JSON_VALUE)) {
            
            // 3. 【关键】读取流并缓存为字节数组
            byte[] bodyData = feign.Util.toByteArray(response.body().asInputStream());
            
            // 4. 将字节数组转为字符串，用于检查业务状态码
            String bodyString = new String(bodyData, StandardCharsets.UTF_8);
            log.debug("CustomBusinessDecoder: 响应内容 = {}", bodyString);

            try {
                // 5. 解析 JSON 检查业务码
                JsonNode jsonNode = objectMapper.readTree(bodyString);
                if (jsonNode.has("code")) {
                    int code = jsonNode.get("code").asInt();
                    String msg = jsonNode.has("msg") ? jsonNode.get("msg").asText() : jsonNode.has("message") ? jsonNode.get("message").asText() : "Unknown Error";
                    
                    // 6. 判断：如果不是 200，说明业务失败，抛出 DecodeException
                    // Feign 会将 DecodeException 交给 ErrorDecoder，进而触发 FallbackFactory
                    if (code != 200) {
                        log.error("CustomBusinessDecoder: 检测到业务错误响应，code={}, msg={}", code, msg);
                        // 必须抛出 DecodeException，才能让 Feign 正确触发 FallbackFactory
                        throw new DecodeException(response.status(), "Business Error: code=" + code + ", msg=" + msg, response.request());
                    }
                }
            } catch (DecodeException e) {
                // DecodeException 需要继续往上抛
                throw e;
            } catch (Exception e) {
                log.warn("CustomBusinessDecoder: JSON 解析异常，继续正常处理", e);
                // 其他异常不抛出，继续使用原始响应
            }

            // 7. 【核心】将读完的流重新包装成 Response Body
            Response newResponse = response.toBuilder()
                    .body(bodyData) 
                    .build();

            // 8. 交给 Spring 默认解码器
            return delegate.decode(newResponse, type);
        }

        // 如果不是 JSON，直接交给默认解码器
        return delegate.decode(response, type);
    }
}