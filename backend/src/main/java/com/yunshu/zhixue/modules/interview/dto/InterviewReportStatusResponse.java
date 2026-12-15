package com.yunshu.zhixue.modules.interview.dto;

public record InterviewReportStatusResponse(
        String status,
        String errorCode,
        InterviewReportResponse report
) {
}