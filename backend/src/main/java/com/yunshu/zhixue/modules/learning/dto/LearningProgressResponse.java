package com.yunshu.zhixue.modules.learning.dto;

public record LearningProgressResponse(
        String stageId,
        String stageName,
        String directionId,
        String directionName,
        int totalRequired,
        int completedRequired,
        int progressPct
) {
}