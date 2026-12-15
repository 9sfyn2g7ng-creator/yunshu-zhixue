package com.yunshu.zhixue.modules.learning.mapper.row;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class LearningActivityRow {
    private Long courseId;
    private LocalDateTime lastViewedAt;
    private LocalDateTime completedAt;
    private LocalDateTime activityAt;
}