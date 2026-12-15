package com.yunshu.zhixue.modules.learning.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.OffsetDateTime;

public record StudentCourseCard(
        String id,
        String name,
        String description,
        String coverUrl,
        String bilibiliUrl,
        String bvid,
        Integer durationSeconds,
        int videoCount,
        Integer lastPage,
        String upName,
        String difficulty,
        JsonNode tags,
        boolean isRequired,
        boolean isCompleted,
        String stageId,
        String stageName,
        String directionId,
        String directionName,
        boolean isFavorited,
        OffsetDateTime favoritedAt,
        OffsetDateTime lastViewedAt,
        OffsetDateTime completedAt
) {
}