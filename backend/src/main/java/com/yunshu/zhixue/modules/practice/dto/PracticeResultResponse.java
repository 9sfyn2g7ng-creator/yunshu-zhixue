package com.yunshu.zhixue.modules.practice.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record PracticeResultResponse(
        String sessionId,
        String mode,
        String status,
        String gradingStatus,
        int questionCount,
        int correctCount,
        int accuracy,
        Integer score,
        int total,
        List<TypeStat> byType,
        List<ReviewItem> review,
        OffsetDateTime submittedAt,
        String gradingError,
        long elapsedMs
) {

    public record TypeStat(String type, int total, int correct, int accuracy) {
    }

    public record ReviewItem(
            ReviewQuestion question,
            com.fasterxml.jackson.databind.JsonNode answerValue,
            BigDecimal score,
            BigDecimal maxScore,
            Boolean isCorrect,
            com.fasterxml.jackson.databind.JsonNode scorePointHits,
            String aiComment,
            OffsetDateTime judgedAt
    ) {
    }

    public record ReviewQuestion(
            String id,
            String courseId,
            String type,
            String stem,
            com.fasterxml.jackson.databind.JsonNode options,
            String difficulty,
            com.fasterxml.jackson.databind.JsonNode answer,
            String explanation,
            com.fasterxml.jackson.databind.JsonNode scorePoints
    ) {
    }
}