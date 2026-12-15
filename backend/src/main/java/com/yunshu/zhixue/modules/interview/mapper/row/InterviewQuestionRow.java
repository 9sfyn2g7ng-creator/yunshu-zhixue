package com.yunshu.zhixue.modules.interview.mapper.row;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 会话题目 + 本人作答；reference_answer / follow_up_hint 只供服务端生成报告与追问。
 */
@Data
public class InterviewQuestionRow {
    private Integer sortOrder;
    private Long sessionQuestionId;
    private Long questionId;
    private Long parentId;
    private String questionType;
    private String questionText;
    private String difficulty;
    private String position;
    private String round;
    private String referenceAnswer;
    private String followUpHint;

    private Long answerId;
    private String answerText;
    private String followUpQuestion;
    private String followUpAnswer;
    private BigDecimal score;
    private String comment;
    private LocalDateTime answeredAt;
    private LocalDateTime followUpAnsweredAt;
}