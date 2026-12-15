package com.yunshu.zhixue.modules.interview.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("interview_answer")
public class InterviewAnswer {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sessionId;
    private Long sessionQuestionId;
    private Long questionId;
    private String answerText;
    private String followUpQuestion;
    private String followUpAnswer;
    private BigDecimal score;
    private String comment;
    private LocalDateTime answeredAt;
    private LocalDateTime followUpAnsweredAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}