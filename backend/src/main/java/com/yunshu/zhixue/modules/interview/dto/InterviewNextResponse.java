package com.yunshu.zhixue.modules.interview.dto;

public record InterviewNextResponse(
        InterviewQuestionPublic nextQuestion,
        int currentIndex,
        boolean canSubmit
) {
}