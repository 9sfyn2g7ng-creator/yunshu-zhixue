package com.yunshu.zhixue.modules.student.dto;

public record AdminStudentStatsResponse(
        long total,
        long active,
        long disabled,
        long cancelled
) {
}