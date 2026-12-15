package com.yunshu.zhixue.modules.learning.mapper.row;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PracticeActivityRow {
    private Long courseId;
    private Long stageId;
    private LocalDateTime activityAt;
}