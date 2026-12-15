package com.yunshu.zhixue.modules.analytics.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryResponse(
        Students students,
        Activity activity,
        Learning learning,
        Practice practice,
        Interview interview,
        List<CourseView> courseViews,
        Meta meta
) {

    public record Students(
            long totalRegistered,
            long activeStudents,
            long cancelledStudents,
            long newStudents
    ) {
    }

    public record Activity(long dau, long wau) {
    }

    public record Learning(
            long completedCourses,
            int stageCompletionRate,
            int directionCompletionRate,
            List<DirectionCompletion> directions
    ) {
    }

    public record DirectionCompletion(String id, String name, int completionRate) {
    }

    public record Practice(
            long practiceCount,
            long examCount,
            BigDecimal examAvgScore,
            int examPassRate,
            long wrongTotal
    ) {
    }

    public record Interview(
            long interviewCount,
            BigDecimal avgTotalScore,
            BigDecimal avgBasicScore,
            BigDecimal avgProjectScore,
            BigDecimal avgExpressionScore,
            long reportDownloadCount
    ) {
    }

    public record CourseView(
            String id,
            String name,
            String directionName,
            String stageName,
            long viewerCount,
            long completedCount
    ) {
    }

    public record Meta(
            String dateFrom,
            String dateTo,
            String directionId,
            String stageId,
            boolean selfReported
    ) {
    }
}