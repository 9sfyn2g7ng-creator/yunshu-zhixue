package com.yunshu.zhixue.modules.practice.dto;

/**
 * AI 错题讲解请求；question 为空时生成首次讲解，有值时回答学员追问。
 */
public record WrongQuestionAiExplainRequest(
        String question
) {
}