package com.yunshu.zhixue.modules.learning.mapper.row;

import lombok.Data;

@Data
public class HomeSummaryRow {
    private Long completedCourses;
    private Long practiceCount;
    private Long wrongCount;
    private Long interviewCount;
}