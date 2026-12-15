package com.yunshu.zhixue.modules.identity.dto;

import java.time.OffsetDateTime;

public record OperationLogResponse(
        String id,
        String adminUserId,
        String adminName,
        String adminAccount,
        String action,
        String objectType,
        String objectId,
        String detail,
        String requestId,
        String ip,
        OffsetDateTime createdAt,
        OffsetDateTime deletedAt,
        String deletedBy,
        String deletedByName
) {
}