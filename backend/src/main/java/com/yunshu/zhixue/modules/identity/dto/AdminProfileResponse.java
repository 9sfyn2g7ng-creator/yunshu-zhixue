package com.yunshu.zhixue.modules.identity.dto;

import java.time.OffsetDateTime;

public record AdminProfileResponse(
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