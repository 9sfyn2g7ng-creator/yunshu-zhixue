package com.yunshu.zhixue.modules.student.dto;

public record AdminStudentDetailResponse(
        AdminStudentProfileResponse student,
        LearningSummaryResponse learningSummary,
        PracticeSummaryResponse practiceSummary,
        InterviewSummaryResponse interviewSummary
) {
}