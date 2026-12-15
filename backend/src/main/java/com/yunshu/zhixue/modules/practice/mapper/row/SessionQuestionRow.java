package com.yunshu.zhixue.modules.practice.mapper.row;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 会话内题目 + 本人作答 + 判分结果。
 */
@Data
public class SessionQuestionRow {
    private Integer sortOrder;
    private Long questionId;
    private Long courseId;
    private String type;
    private String stem;
    private String optionsJson;
    private String answerJson;
    private String explanation;
    private String difficulty;
    private String scorePointsJson;

    private Long answerId;
    private String answerValueJson;
    private LocalDateTime answerSavedAt;
    private BigDecimal score;
    private BigDecimal maxScore;
    private Boolean isCorrect;
    private String scorePointHitsJson;
    private String aiComment;
    private LocalDateTime judgedAt;
}