package com.yunshu.zhixue.modules.analytics.mapper.row;

import lombok.Data;

@Data
public class CourseViewRow {
    private Long courseId;
    private String courseName;
    private String directionName;
    private String stageName;
    private Long viewerCount;
    private Long completedCount;
}