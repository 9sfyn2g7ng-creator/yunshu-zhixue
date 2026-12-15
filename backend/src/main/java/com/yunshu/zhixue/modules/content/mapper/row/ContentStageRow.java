package com.yunshu.zhixue.modules.content.mapper.row;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ContentStageRow {
    private Long id;
    private Long directionId;
    private String directionName;
    private String name;
    private String description;
    private Integer sortOrder;
    private String status;
    private Long createdBy;
    private Long updatedBy;
    private Long reviewedBy;
    private LocalDateTime reviewedAt;
    private String rejectReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long courseCount;
}