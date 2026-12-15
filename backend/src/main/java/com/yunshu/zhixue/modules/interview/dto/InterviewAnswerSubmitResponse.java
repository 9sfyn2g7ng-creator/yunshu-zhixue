package com.yunshu.zhixue.modules.interview.dto;

public record InterviewAnswerSubmitResponse(
        String questionId,
        String followUpQuestion,
        String followUpStatus,
        InterviewQuestionPublic nextQuestion,
        int currentIndex,
        boolean canSubmit
) {
}