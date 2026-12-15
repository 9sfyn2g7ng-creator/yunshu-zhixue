package com.yunshu.zhixue.modules.content.dto;

import java.util.List;

public record ContentOptionsResponse(
        List<DirectionOption> directions,
        List<StageOption> stages,
        List<CourseOption> courses
) {

    public record DirectionOption(String id, String name, String status, int sortOrder) {
    }

    public record StageOption(String id, String name, String directionId, String directionName,
                              String status, int sortOrder) {
    }

    public record CourseOption(String id, String name, String stageId, String stageName,
                               String directionId, String directionName, String coverImageUrl,
                               String status, int sortOrder) {
    }
}