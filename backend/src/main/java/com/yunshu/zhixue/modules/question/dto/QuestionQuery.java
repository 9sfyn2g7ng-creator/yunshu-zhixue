package com.yunshu.zhixue.modules.question.dto;

public record QuestionQuery(String keyword, String type, String status, Long courseId,
                            int page, int pageSize) {
}