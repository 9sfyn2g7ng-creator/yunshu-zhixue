package com.yunshu.zhixue.modules.interview.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record InterviewSessionView(
        String id,
        String directionId,
        String difficulty,
        String position,
        String round,
        String status,
        int currentIndex,
        OffsetDateTime startedAt,
        OffsetDateTime expiresAt,
        OffsetDateTime submittedAt,
        OffsetDateTime lastActivityAt,
        List<InterviewQuestionPublic> questions,
        List<InterviewAnswerDraft> answers,
        int completedQuestions,
        int totalQuestions,
        boolean canSubmit
) {
}