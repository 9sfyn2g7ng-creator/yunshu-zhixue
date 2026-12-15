package com.yunshu.zhixue.modules.interview.mapper.row;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class InterviewSessionSummaryRow {
    private Long id;
    private Long directionId;
    private String directionName;
    private String difficulty;
    private String position;
    private String round;
    private String status;
    private BigDecimal totalScore;
    private LocalDateTime startedAt;
    private LocalDateTime submittedAt;
    private LocalDateTime createdAt;
}