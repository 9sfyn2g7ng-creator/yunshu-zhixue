package com.yunshu.zhixue.modules.question.dto;

import java.time.OffsetDateTime;

public record InterviewQuestionResponse(
        String id,
        String directionId,
        String directionName,
        String position,
        String difficulty,
        String round,
        String questionText,
        String referenceAnswer,
        String followUpHint,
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