package com.yunshu.zhixue.modules.question.dto;

import java.util.List;

public record QuestionBankOptionsResponse(
        List<DirectionOption> directions,
        List<CourseOption> courses
) {

    public record DirectionOption(String id, String name, String status) {
    }

    public record CourseOption(String id, String name, String directionId, String directionName,
                               String stageId, String stageName, String status) {
    }
}