package com.yunshu.zhixue.modules.practice.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.OffsetDateTime;

public record SaveAnswerResponse(
        String questionId,
        JsonNode answerValue,
        OffsetDateTime savedAt,
        JsonNode feedback
) {
}