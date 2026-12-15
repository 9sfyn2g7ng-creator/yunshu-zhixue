package com.yunshu.zhixue.modules.question.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

/**
 * AI 识别结果。只填充表单字段，所属课程仍需人工选择。
 */
public record ParsedQuestionResponse(
        String type,
        String stem,
        List<String> options,
        JsonNode answer,
        String explanation,
        String difficulty,
        List<String> scorePoints,
        List<String> warnings
) {
}