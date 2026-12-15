package com.yunshu.zhixue.modules.content.dto;

import java.time.OffsetDateTime;

public record StageResponse(
        String id,
        String directionId,
        String directionName,
        String name,
        String description,
        String status,
        int sortOrder,
        long courseCount,
        String createdBy,
        String updatedBy,
        String reviewedBy,
        OffsetDateTime reviewedAt,
        String rejectReason,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}