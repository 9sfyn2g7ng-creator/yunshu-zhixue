package com.yunshu.zhixue.modules.question.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record InterviewQuestionRequest(
        @NotNull(message = "请选择所属方向")
        Long directionId,
        @NotBlank(message = "请输入岗位")
        @Size(max = 100, message = "岗位不能超过 100 字符")
        String position,
        @NotBlank(message = "请选择难度")
        String difficulty,
        @NotBlank(message = "请输入轮次")
        @Size(max = 20, message = "轮次不能超过 20 字符")
        String round,
        @NotBlank(message = "请输入题目")
        String questionText,
        @NotBlank(message = "请输入参考答案")
        String referenceAnswer,
        String followUpHint,
        OffsetDateTime updatedAt
) {
}