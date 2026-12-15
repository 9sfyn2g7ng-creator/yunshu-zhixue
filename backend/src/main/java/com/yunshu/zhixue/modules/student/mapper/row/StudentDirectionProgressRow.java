package com.yunshu.zhixue.modules.student.mapper.row;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学员最近学习方向及其必修课完成情况；stage 字段用于详情页阶段进度。
 */
@Data
public class StudentDirectionProgressRow {
    private Long studentId;
    private Long directionId;
    private String directionName;
    private Long stageId;
    private String stageName;
    private LocalDateTime lastActivityAt;
    private Long totalRequired;
    private Long completedRequired;
}