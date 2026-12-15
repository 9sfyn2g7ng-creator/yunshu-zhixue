package com.yunshu.zhixue.modules.identity.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record AdminUserUpdateRequest(
        @Size(min = 1, max = 50, message = "显示名长度必须为 1-50 字符")
        String name,

        @Pattern(regexp = "super_admin|content_operator|customer_service", message = "角色不合法")
        String role,

        @NotNull(message = "updated_at 不能为空")
        OffsetDateTime updatedAt
) {
}