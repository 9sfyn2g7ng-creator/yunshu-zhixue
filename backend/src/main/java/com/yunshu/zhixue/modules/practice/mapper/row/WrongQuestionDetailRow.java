package com.yunshu.zhixue.modules.practice.mapper.row;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 错题解析详情；仅在学员错题本中存在该题时可读取。
 */
@Data
public class WrongQuestionDetailRow {
    private Long questionId;
    private Long courseId;
    private String courseName;
    private String type;
    private String stem;
    private String optionsJson;
    private String answerJson;
    private String explanation;
    private String difficulty;
    private String scorePointsJson;
    private LocalDateTime lastWrongAt;
}