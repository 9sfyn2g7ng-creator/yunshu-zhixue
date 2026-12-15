package com.yunshu.zhixue.modules.student.dto;

/**
 * 阶段学习进度：已学完必修课 / 已上架必修课，学员自报完成。
 */
public record StageProgressResponse(
        String directionId,
        String directionName,
        String stageId,
        String stageName,
        long totalRequiredCourses,
        long completedRequiredCourses,
        int progressPct
) {
}