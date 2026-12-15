package com.yunshu.zhixue.modules.student.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record InterviewSessionResponse(
        String id,
        String directionId,
        String directionName,
        String difficulty,
        String position,
        String round,
        String status,
        BigDecimal totalScore,
        OffsetDateTime startedAt,
        OffsetDateTime submittedAt,
        OffsetDateTime createdAt
) {
}