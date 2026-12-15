package com.yunshu.zhixue.modules.content.dto;

public record CourseQuery(String keyword, String status, Long directionId, Long stageId,
                          String difficulty, int page, int pageSize) {
}