package com.yunshu.zhixue.modules.student.dto;

import java.math.BigDecimal;

/**
 * latestReportId 仅超级管理员可见；客服拿不到报告入口。
 */
public record InterviewSummaryResponse(
        long interviewCount,
        BigDecimal avgTotalScore,
        String latestReportId
) {
}