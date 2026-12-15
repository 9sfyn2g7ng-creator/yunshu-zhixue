package com.yunshu.zhixue.modules.practice.dto;

import java.time.OffsetDateTime;

public record PracticeSessionSummaryResponse(
        String id,
        String mode,
        String title,
        int questionCount,
        String status,
        String gradingStatus,
        long elapsedMs,
        OffsetDateTime submittedAt,
        OffsetDateTime createdAt,
        OffsetDateTime lastActivityAt,
        ResultSummary resultSummary
) {

    public record ResultSummary(int correctCount, int accuracy, Integer score, int total) {
    }
}