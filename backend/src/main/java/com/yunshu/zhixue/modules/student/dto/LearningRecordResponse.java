package com.yunshu.zhixue.modules.student.dto;

import java.time.OffsetDateTime;

public record LearningRecordResponse(
        String courseId,
        String courseName,
        String directionId,
        String directionName,
        String stageId,
        String stageName,
        OffsetDateTime lastViewedAt,
        OffsetDateTime completedAt
) {
}