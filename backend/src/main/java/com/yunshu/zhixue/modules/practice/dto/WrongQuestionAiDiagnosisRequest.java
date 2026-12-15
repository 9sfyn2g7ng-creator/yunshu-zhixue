package com.yunshu.zhixue.modules.practice.dto;

/**
 * AI 薄弱点诊断范围；为空时统计全部错题。
 */
public record WrongQuestionAiDiagnosisRequest(
        Long courseId,
        Long stageId
) {
}