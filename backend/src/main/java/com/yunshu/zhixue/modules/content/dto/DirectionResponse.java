package com.yunshu.zhixue.modules.content.dto;

import java.time.OffsetDateTime;

public record DirectionResponse(
        String id,
        String name,
        String description,
        String status,
        int sortOrder,
        long stageCount,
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