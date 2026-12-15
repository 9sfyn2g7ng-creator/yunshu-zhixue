package com.yunshu.zhixue.modules.practice.mapper.row;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PracticeSessionSummaryRow {
    private Long id;
    private String mode;
    private String title;
    private Integer questionCount;
    private String status;
    private String gradingStatus;
    private Long elapsedMs;
    private LocalDateTime submittedAt;
    private LocalDateTime createdAt;
    private LocalDateTime lastActivityAt;
    private Long correctCount;
    private BigDecimal scoreSum;
    private BigDecimal maxSum;
}