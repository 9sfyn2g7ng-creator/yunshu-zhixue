package com.yunshu.zhixue.modules.analytics.dto;

import java.util.List;

public record DashboardTrendResponse(String metric, List<TrendPoint> points) {

    public record TrendPoint(String date, long value) {
    }
}