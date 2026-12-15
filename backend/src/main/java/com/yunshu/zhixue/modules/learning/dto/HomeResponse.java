package com.yunshu.zhixue.modules.learning.dto;

import java.util.List;

public record HomeResponse(
        ContinueLearning continueLearning,
        List<HomeDirection> directions,
        List<StudentCourseCard> recommendedCourses,
        HomeSummary summary
) {

    public record ContinueLearning(
            StudentCourseCard course,
            StageRef stage,
            DirectionRef direction,
            String reason,
            int stageCompleted,
            int stageTotal,
            int stageProgressPct
    ) {
    }

    public record StageRef(String id, String name) {
    }

    public record DirectionRef(String id, String name) {
    }

    public record HomeDirection(
            String id,
            String name,
            String description,
            int stageCount,
            int courseCount,
            int completedCourses,
            int progressPct
    ) {
    }

    public record HomeSummary(
            long completedCourses,
            long practiceCount,
            long wrongCount,
            long interviewCount
    ) {
    }
}