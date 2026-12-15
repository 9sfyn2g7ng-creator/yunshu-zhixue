package com.yunshu.zhixue.modules.learning.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StudyPlanUpdateRequest(
        @NotNull(message = "weekly_days 不能为空")
        @Min(value = 1, message = "每周学习天数至少为 1")
        @Max(value = 7, message = "每周学习天数最多为 7")
        Integer weeklyDays,

        @NotNull(message = "weekly_courses 不能为空")
        @Min(value = 1, message = "每周完成课程数至少为 1")
        @Max(value = 20, message = "每周完成课程数最多为 20")
        Integer weeklyCourses
) {
}