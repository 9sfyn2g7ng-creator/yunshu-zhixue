package com.yunshu.zhixue.modules.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "登录方式不能为空")
        @Pattern(regexp = "password|code", message = "登录方式只能是 password 或 code")
        String loginType,

        @NotBlank(message = "账号类型不能为空")
        @Pattern(regexp = "phone|email", message = "账号类型只能是 phone 或 email")
        String accountType,

        @NotBlank(message = "账号不能为空")
        @Size(max = 254, message = "账号长度不能超过 254 字符")
        String account,

        String password,

        String verificationCode
) {
}