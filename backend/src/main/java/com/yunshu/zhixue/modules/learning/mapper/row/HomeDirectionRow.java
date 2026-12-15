package com.yunshu.zhixue.modules.learning.mapper.row;

import lombok.Data;

@Data
public class HomeDirectionRow {
    private Long id;
    private String name;
    private String description;
    private Long stageCount;
    private Long courseCount;
    private Long completedCourses;
}