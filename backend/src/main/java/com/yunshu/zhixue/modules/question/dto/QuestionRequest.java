package com.yunshu.zhixue.modules.question.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record QuestionRequest(
        @NotNull(message = "请选择所属课程")
        Long courseId,
        @NotBlank(message = "请选择题型")
        String type,
        @NotBlank(message = "请输入题干")
        String stem,
        JsonNode options,
        JsonNode answer,
        String explanation,
        @NotBlank(message = "请选择难度")
        String difficulty,
        JsonNode scorePoints,
        OffsetDateTime updatedAt
) {
}