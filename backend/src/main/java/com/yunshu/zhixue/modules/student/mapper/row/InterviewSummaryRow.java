package com.yunshu.zhixue.modules.student.mapper.row;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class InterviewSummaryRow {
    private Long interviewCount;
    private BigDecimal avgTotalScore;
}