package com.yunshu.zhixue.modules.question.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.OffsetDateTime;

public record QuestionResponse(
        String id,
        String courseId,
        String courseName,
        String directionId,
        String directionName,
        String stageId,
        String stageName,
        String type,
        String stem,
        JsonNode options,
        JsonNode answer,
        String explanation,
        String difficulty,
        JsonNode scorePoints,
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