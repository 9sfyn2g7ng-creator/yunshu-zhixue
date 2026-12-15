package com.yunshu.zhixue.modules.practice.mapper.row;

import lombok.Data;

/**
 * AI 薄弱点诊断用的错题样本行。
 */
@Data
public class WrongQuestionDiagnosisRow {
    private Long questionId;
    private String type;
    private String difficulty;
    private String stem;
    private Long courseId;
    private String courseName;
    private Long stageId;
    private String stageName;
}