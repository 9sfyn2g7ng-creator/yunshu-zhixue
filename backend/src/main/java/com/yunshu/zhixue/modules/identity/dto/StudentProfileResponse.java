package com.yunshu.zhixue.modules.identity.dto;

import java.time.OffsetDateTime;

public record StudentProfileResponse(
        String id,
        String nickname,
        String avatarFileId,
        String avatarUrl,
        String accountType,
        String accountMasked,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime lastLoginAt
) {
}