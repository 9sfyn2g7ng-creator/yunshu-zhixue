package com.yunshu.zhixue.modules.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminLoginRequest(
        @NotBlank(message = "账号不能为空")
        @Size(max = 100, message = "账号长度不能超过 100 字符")
        String account,

        @NotBlank(message = "密码不能为空")
        String password
) {
}