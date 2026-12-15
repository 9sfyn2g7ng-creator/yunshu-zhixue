package com.yunshu.zhixue.modules.question.dto;

public record InterviewQuestionQuery(String keyword, String status, Long directionId,
                                     String difficulty, int page, int pageSize) {
}