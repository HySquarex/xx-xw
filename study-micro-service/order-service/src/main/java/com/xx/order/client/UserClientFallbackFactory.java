package com.xx.order.client;

import com.xx.micro.common.result.Result;
import com.xx.user.dto.UserResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 用户服务 Feign 降级工厂
 * <p>
 * 当用户服务不可用或超时时，提供降级处理
 * </p>
 */
@Slf4j
@Component
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {

    /**
     * 创建降级代理实例
     *
     * @param cause 触发降级的原因（异常）
     * @return 降级实现
     */
    @Override
    public UserClient create(Throwable cause) {
        log.error("用户服务调用降级，原因：{}", cause.getMessage());

        return new UserClient() {
            @Override
            public Result<UserResponse> getUserById(Long id) {
                // 返回降级数据
                Result<UserResponse> result = new Result<>();
                result.setCode(503);
                result.setMessage("用户服务暂时不可用，请稍后重试");

                UserResponse response = new UserResponse();
                response.setId(id);
                response.setUsername("未知用户");
                response.setNickname("未知用户");
                result.setData(response);

                return result;
            }
        };
    }
}
