package com.yunshu.zhixue.modules.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "账号类型不能为空")
        @Pattern(regexp = "phone|email", message = "账号类型只能是 phone 或 email")
        String accountType,

        @NotBlank(message = "账号不能为空")
        @Size(max = 254, message = "账号长度不能超过 254 字符")
        String account,

        @NotBlank(message = "验证码不能为空")
        @Pattern(regexp = "\\d{6}", message = "验证码必须是 6 位数字")
        String verificationCode,

        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 64, message = "密码长度必须为 6-64 字符")
        String password,

        @Size(max = 50, message = "昵称不能超过 50 字符")
        String nickname,

        @NotNull(message = "请先同意用户协议")
        Boolean agreement
) {
}