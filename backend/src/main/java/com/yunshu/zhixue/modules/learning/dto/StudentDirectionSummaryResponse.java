package com.yunshu.zhixue.modules.learning.dto;

public record StudentDirectionSummaryResponse(
        String id,
        String name,
        String description,
        int stageCount,
        int courseCount,
        int completedCourses,
        int progressPct
) {
}