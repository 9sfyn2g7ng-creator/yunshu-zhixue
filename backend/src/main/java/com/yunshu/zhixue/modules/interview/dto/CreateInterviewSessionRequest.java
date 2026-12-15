package com.yunshu.zhixue.modules.interview.dto;

public record CreateInterviewSessionRequest(
        Long directionId,
        String difficulty
) {
}