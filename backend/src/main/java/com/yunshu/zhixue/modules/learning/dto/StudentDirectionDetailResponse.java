package com.yunshu.zhixue.modules.learning.dto;

import java.util.List;

public record StudentDirectionDetailResponse(
        DirectionInfo direction,
        List<StageDetail> stages
) {

    public record DirectionInfo(
            String id,
            String name,
            String description,
            int stageCount,
            int courseCount,
            int completedCourses,
            int progressPct
    ) {
    }

    public record StageDetail(
            String id,
            String name,
            String description,
            int courseCount,
            int requiredCourseCount,
            int completedRequired,
            int progressPct,
            List<StudentCourseCard> courses
    ) {
    }
}