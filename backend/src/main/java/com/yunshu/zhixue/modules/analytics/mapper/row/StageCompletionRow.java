package com.yunshu.zhixue.modules.analytics.mapper.row;

import lombok.Data;

@Data
public class StageCompletionRow {
    private Long stageId;
    private Long directionId;
    private String directionName;
    private Long totalRequired;
    private Long startedStudents;
    private Long completedStudents;
}