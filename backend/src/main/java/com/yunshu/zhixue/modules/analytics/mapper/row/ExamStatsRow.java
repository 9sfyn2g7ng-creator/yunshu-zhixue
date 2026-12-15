package com.yunshu.zhixue.modules.analytics.mapper.row;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ExamStatsRow {
    private BigDecimal avgScore;
    private BigDecimal passRate;
}