package com.yunshu.zhixue.modules.analytics.mapper.row;

import lombok.Data;

import java.time.LocalDate;

@Data
public class TrendRow {
    private LocalDate day;
    private Long value;
}