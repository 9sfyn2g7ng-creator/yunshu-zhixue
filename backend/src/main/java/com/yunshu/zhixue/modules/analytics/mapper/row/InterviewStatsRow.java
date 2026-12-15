package com.yunshu.zhixue.modules.analytics.mapper.row;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class InterviewStatsRow {
    private Long interviewCount;
    private BigDecimal avgTotalScore;
    private BigDecimal avgBasicScore;
    private BigDecimal avgProjectScore;
    private BigDecimal avgExpressionScore;
    private Long reportDownloadCount;
}