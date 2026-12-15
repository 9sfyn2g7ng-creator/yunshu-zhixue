package com.yunshu.zhixue.modules.question.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("question")
public class Question {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long courseId;
    private String type;
    private String stem;
    @TableField("options")
    private String optionsJson;
    @TableField("answer")
    private String answerJson;
    private String explanation;
    private String difficulty;
    @TableField("score_points")
    private String scorePointsJson;
    private String status;
    private Long createdBy;
    private Long updatedBy;
    private Long reviewedBy;
    private LocalDateTime reviewedAt;
    private String rejectReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}