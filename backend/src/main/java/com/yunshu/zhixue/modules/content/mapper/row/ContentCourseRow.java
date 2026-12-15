package com.yunshu.zhixue.modules.content.mapper.row;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ContentCourseRow {
    private Long id;
    private Long stageId;
    private String stageName;
    private Long directionId;
    private String directionName;
    private String name;
    private String description;
    private String coverUrl;
    private Long coverFileId;
    private String bilibiliUrl;
    private String bvid;
    private Integer durationSeconds;
    private Integer videoCount;
    private String upName;
    private String difficulty;
    private String tags;
    private Boolean isRequired;
    private Integer sortOrder;
    private String status;
    private Boolean isRecommended;
    private Long createdBy;
    private Long updatedBy;
    private Long reviewedBy;
    private LocalDateTime reviewedAt;
    private String rejectReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}