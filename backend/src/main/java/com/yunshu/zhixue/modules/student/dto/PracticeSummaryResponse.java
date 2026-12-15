package com.yunshu.zhixue.modules.student.dto;

import java.math.BigDecimal;

public record PracticeSummaryResponse(
        long practiceCount,
        long examCount,
        BigDecimal examAvgScore,
        long wrongCount
) {
}