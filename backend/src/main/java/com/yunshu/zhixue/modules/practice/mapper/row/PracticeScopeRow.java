package com.yunshu.zhixue.modules.practice.mapper.row;

import lombok.Data;

/**
 * 练习范围元数据；stage / course 二选一有值。
 */
@Data
public class PracticeScopeRow {
    private Long stageId;
    private String stageName;
    private String stageStatus;
    private Long directionId;
    private String directionName;
    private String directionStatus;
    private Long courseId;
    private String courseName;
    private String courseStatus;
}