package com.yunshu.zhixue.modules.practice.dto;

import java.util.List;

public record WrongQuestionAiDiagnosisResponse(
        int questionCount,
        List<CourseStat> courses,
        String summary,
        List<String> weakPoints,
        List<String> errorPatterns,
        List<String> suggestions,
        String modelName,
        String promptVersion
) {

    public record CourseStat(
            String courseId,
            String courseName,
            String stageName,
            long count
    ) {
    }
}