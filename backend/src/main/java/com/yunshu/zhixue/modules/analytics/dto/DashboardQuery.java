package com.yunshu.zhixue.modules.analytics.dto;

import java.time.LocalDate;

public record DashboardQuery(
        LocalDate dateFrom,
        LocalDate dateTo,
        Long directionId,
        Long stageId
) {
}