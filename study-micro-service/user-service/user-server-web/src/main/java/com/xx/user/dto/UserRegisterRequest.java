package com.xx.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.io.Serializable;

/**
 * 用户注册请求 DTO
 * <p>
 * 用于接收前端传递的注册参数，并进行校验
 * </p>
 */
@Data
public class UserRegisterRequest implements Serializable {

    /**
     * 用户名（必填，长度 3-20）
     */
    @NotBlank(message = "用户名不能为空")
    //@Pattern(regexp = "^[a-zA-Z0-9_]{3,20}$", message = "用户名必须是 3-20 位的字母、数字或下划线")
    private String username;

    /**
     * 密码（必填，长度 6-20）
     */
    @NotBlank(message = "密码不能为空")
    //@Pattern(regexp = "^.{6,20}$", message = "密码长度必须是 6-20 位")
    private String password;

    /**
     * 昵称（可选）
     */
    private String nickname;

    /**
     * 邮箱（可选，需符合邮箱格式）
     */
    //@Email(message = "邮箱格式不正确")
    private String email;

    /**
     * 手机号（可选，11 位数字）
     */
    //@Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
}
