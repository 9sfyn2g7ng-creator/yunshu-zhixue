package com.yunshu.zhixue.modules.interview.dto;

import java.time.OffsetDateTime;

public record InterviewAnswerDraft(
        String questionId,
        String answerText,
        String followUpQuestion,
        String followUpAnswer,
        String followUpStatus,
        OffsetDateTime answeredAt,
        OffsetDateTime followUpAnsweredAt
) {
}