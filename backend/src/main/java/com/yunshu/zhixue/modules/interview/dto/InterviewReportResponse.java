package com.yunshu.zhixue.modules.interview.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record InterviewReportResponse(
        String id,
        String sessionId,
        String reportNo,
        String directionId,
        String directionName,
        String difficulty,
        String position,
        String round,
        BigDecimal totalScore,
        BigDecimal basicScore,
        BigDecimal projectScore,
        BigDecimal expressionScore,
        String strengths,
        String weaknesses,
        String suggestions,
        List<QuestionReview> questionReviews,
        OffsetDateTime submittedAt,
        OffsetDateTime generatedAt,
        String promptVersion,
        String modelName
) {

    public record QuestionReview(
            String questionText,
            String answerText,
            String followUpQuestion,
            String followUpAnswer,
            BigDecimal score,
            String comment,
            String referenceAnswer
    ) {
    }
}