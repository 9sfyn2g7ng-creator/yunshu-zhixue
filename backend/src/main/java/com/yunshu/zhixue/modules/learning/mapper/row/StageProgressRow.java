package com.yunshu.zhixue.modules.learning.mapper.row;

import lombok.Data;

@Data
public class StageProgressRow {
    private Long stageId;
    private String stageName;
    private Long directionId;
    private String directionName;
    private Long totalRequired;
    private Long completedRequired;
}