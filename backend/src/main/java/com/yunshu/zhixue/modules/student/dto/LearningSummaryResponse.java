package com.yunshu.zhixue.modules.student.dto;

import java.util.List;

public record LearningSummaryResponse(
        long completedCourses,
        List<StageProgressResponse> stages
) {
}