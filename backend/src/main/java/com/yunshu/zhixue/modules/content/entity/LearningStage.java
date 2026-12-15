package com.yunshu.zhixue.modules.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("learning_stage")
public class LearningStage {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long directionId;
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
}