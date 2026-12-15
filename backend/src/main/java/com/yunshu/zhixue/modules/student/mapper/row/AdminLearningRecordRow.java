package com.yunshu.zhixue.modules.student.mapper.row;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminLearningRecordRow {
    private Long courseId;
    private String courseName;
    private Long directionId;
    private String directionName;
    private Long stageId;
    private String stageName;
    private LocalDateTime lastViewedAt;
    private LocalDateTime completedAt;
}