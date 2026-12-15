package com.yunshu.zhixue.modules.interview.dto;

import java.util.List;

public record InterviewSessionCreateResponse(
        InterviewSessionView session,
        InterviewQuestionPublic firstQuestion,
        List<String> warnings
) {
}