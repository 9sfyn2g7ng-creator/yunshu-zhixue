package com.yunshu.zhixue.modules.practice.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record PracticeSessionView(
        String id,
        String mode,
        String stageId,
        String courseId,
        String title,
        String orderType,
        int questionCount,
        int currentIndex,
        long elapsedMs,
        String timerState,
        String status,
        String gradingStatus,
        OffsetDateTime submittedAt,
        OffsetDateTime deadlineAt,
        OffsetDateTime expiresAt,
        OffsetDateTime lastActivityAt,
        List<PracticeQuestionPublic> questions,
        List<PracticeAnswerDraft> answers
) {
}