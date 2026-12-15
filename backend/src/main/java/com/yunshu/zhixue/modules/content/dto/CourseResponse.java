package com.yunshu.zhixue.modules.content.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.OffsetDateTime;

public record CourseResponse(
        String id,
        String stageId,
        String stageName,
        String directionId,
        String directionName,
        String name,
        String description,
        String coverUrl,
        String coverFileId,
        String coverImageUrl,
        String bilibiliUrl,
        String bvid,
        Integer durationSeconds,
        int videoCount,
        String upName,
        String difficulty,
        JsonNode tags,
        boolean isRequired,
        boolean isRecommended,
        int sortOrder,
        String status,
        String createdBy,
        String updatedBy,
        String reviewedBy,
        OffsetDateTime reviewedAt,
        String rejectReason,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}