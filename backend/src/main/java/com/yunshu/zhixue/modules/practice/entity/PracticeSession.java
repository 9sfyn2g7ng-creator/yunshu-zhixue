package com.yunshu.zhixue.modules.practice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("practice_session")
public class PracticeSession {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private String mode;
    private Long stageId;
    private Long courseId;
    private String title;
    private String orderType;
    private Integer questionCount;
    private Integer currentIndex;
    private Long elapsedMs;
    private String timerState;
    private LocalDateTime lastResumedAt;
    private String status;
    private String gradingStatus;
    private LocalDateTime submittedAt;
    private LocalDateTime deadlineAt;
    private LocalDateTime expiresAt;
    private LocalDateTime lastActivityAt;
    private String resultSnapshot;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}