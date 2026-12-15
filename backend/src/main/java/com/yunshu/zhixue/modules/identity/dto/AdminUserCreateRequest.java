package com.yunshu.zhixue.modules.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AdminUserCreateRequest(
        @NotBlank(message = "登录账号不能为空")
        @Size(max = 100, message = "登录账号不能超过 100 字符")
        String account,

        @NotBlank(message = "初始密码不能为空")
        @Size(min = 6, max = 64, message = "密码长度必须为 6-64 字符")
        String password,

        @NotBlank(message = "显示名不能为空")
        @Size(max = 50, message = "显示名不能超过 50 字符")
        String name,

        @NotBlank(message = "角色不能为空")
        @Pattern(regexp = "super_admin|content_operator|customer_service", message = "角色不合法")
        String role
) {
}