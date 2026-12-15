package com.yunshu.zhixue.modules.identity.dto;

import java.time.OffsetDateTime;

public record AdminUserResponse(
        String id,
        String account,
        String name,
        String role,
        String status,
        OffsetDateTime lastLoginAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}