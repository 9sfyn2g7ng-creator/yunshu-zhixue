package com.yunshu.zhixue.modules.interview.dto;

public record SubmitInterviewAnswerRequest(
        Long questionId,
        String answerText
) {
}