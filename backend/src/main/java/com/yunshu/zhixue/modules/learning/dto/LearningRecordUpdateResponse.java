package com.yunshu.zhixue.modules.learning.dto;

import java.time.OffsetDateTime;

public record LearningRecordUpdateResponse(
        String courseId,
        OffsetDateTime completedAt,
        OffsetDateTime lastViewedAt,
        LearningProgressResponse progress
) {
}