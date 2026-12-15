package com.yunshu.zhixue.modules.learning.mapper.row;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HomeCourseRow {
    private Long id;
    private String name;
    private String description;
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
    private Boolean isCompleted;
    private Long favoriteId;
    private LocalDateTime favoritedAt;
    private LocalDateTime lastViewedAt;
    private LocalDateTime completedAt;
    private String noteContent;
    private Integer notePage;
    private LocalDateTime noteUpdatedAt;
    private Long stageId;
    private String stageName;
    private Long directionId;
    private String directionName;
}