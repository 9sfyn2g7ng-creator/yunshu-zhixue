package com.yunshu.zhixue.modules.practice.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.OffsetDateTime;

public record WrongQuestionDetailResponse(
        WrongQuestionDetail question,
        OffsetDateTime lastWrongAt
) {

    public record WrongQuestionDetail(
            String id,
            String courseId,
            String courseName,
            String type,
            String stem,
            JsonNode options,
            String difficulty,
            JsonNode answer,
            String explanation,
            JsonNode scorePoints
    ) {
    }
}