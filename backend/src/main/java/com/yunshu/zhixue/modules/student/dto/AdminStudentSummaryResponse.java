package com.yunshu.zhixue.modules.student.dto;

import java.time.OffsetDateTime;

/**
 * 后台学员列表项。direction_* 为派生字段：取学员最近产生学习活动的方向。
 */
public record AdminStudentSummaryResponse(
        String id,
        String nickname,
        String accountMasked,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime lastLoginAt,
        long completedCourses,
        long practiceCount,
        long interviewCount,
        String directionId,
        String directionName,
        Integer directionProgressPct
) {
}