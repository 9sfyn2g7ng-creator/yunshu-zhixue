package com.yunshu.zhixue.modules.learning.mapper.row;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DirectionCourseRow {
    private Long stageId;
    private String stageName;
    private String stageDescription;
    private Integer stageSort;
    private Long directionId;
    private String directionName;
    private Long courseId;
    private String courseName;
    private String courseDescription;
    private String coverUrl;
    private Long coverFileId;
    private String bilibiliUrl;
    private String bvid;
    private Integer durationSeconds;
    private Integer videoCount;
    private Integer lastPage;
    private String upName;
    private String difficulty;
    private String tags;
    private Boolean isRequired;
    private Integer courseSort;
    private Boolean isCompleted;
    private Long favoriteId;
    private LocalDateTime favoritedAt;
    private LocalDateTime lastViewedAt;
    private LocalDateTime completedAt;
}