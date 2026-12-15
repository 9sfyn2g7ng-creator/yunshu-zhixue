package com.yunshu.zhixue.modules.learning.dto;

import java.time.LocalDate;

public record StudyPlanResponse(
        int weeklyDays,
        int weeklyCourses,
        WeekStats week,
        StreakStats streak
) {
    public record WeekStats(
            LocalDate startDate,
            LocalDate endDate,
            int studyDays,
            int completedCourses,
            int daysPercent,
            int coursesPercent
    ) {
    }

    public record StreakStats(
            int currentDays,
            int longestDays
    ) {
    }
}