package com.yunshu.zhixue.modules.analytics.mapper.row;

import lombok.Data;

@Data
public class StudentStatsRow {
    private Long totalRegistered;
    private Long activeStudents;
    private Long cancelledStudents;
    private Long newStudents;
}