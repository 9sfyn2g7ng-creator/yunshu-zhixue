package com.yunshu.zhixue.modules.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VerificationCodeRequest(
        @NotBlank(message = "账号类型不能为空")
        @Pattern(regexp = "phone|email", message = "账号类型只能是 phone 或 email")
        String accountType,

        @NotBlank(message = "账号不能为空")
        @Size(max = 254, message = "账号长度不能超过 254 字符")
        String account,

        @NotBlank(message = "验证码用途不能为空")
        @Pattern(regexp = "register|login|reset_password", message = "验证码用途不合法")
        String purpose
) {
}