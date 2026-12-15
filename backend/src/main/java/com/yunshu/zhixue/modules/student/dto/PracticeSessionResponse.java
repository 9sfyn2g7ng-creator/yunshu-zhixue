package com.yunshu.zhixue.modules.student.dto;

import java.time.OffsetDateTime;

public record PracticeSessionResponse(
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
        PracticeResultSummaryResponse resultSummary
) {
}