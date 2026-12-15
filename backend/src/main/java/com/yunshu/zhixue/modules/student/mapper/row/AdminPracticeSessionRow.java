package com.yunshu.zhixue.modules.student.mapper.row;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class AdminPracticeSessionRow {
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
    private Integer correctCount;
    private BigDecimal totalScore;
    private BigDecimal totalMax;
}