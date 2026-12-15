package com.yunshu.zhixue.modules.practice.dto;

public record WrongQuestionAiExplainResponse(
        String content,
        String modelName,
        String promptVersion
) {
}