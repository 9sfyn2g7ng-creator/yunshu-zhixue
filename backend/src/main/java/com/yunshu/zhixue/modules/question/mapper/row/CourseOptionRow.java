package com.yunshu.zhixue.modules.question.mapper.row;

import lombok.Data;

@Data
public class CourseOptionRow {
    private Long id;
    private String name;
    private Long directionId;
    private String directionName;
    private Long stageId;
    private String stageName;
    private String status;
}