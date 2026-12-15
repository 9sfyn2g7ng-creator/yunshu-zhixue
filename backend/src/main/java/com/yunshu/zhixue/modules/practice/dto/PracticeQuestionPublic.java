package com.yunshu.zhixue.modules.practice.dto;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * 答题中的题目视图，不包含答案、解析与得分点。
 */
public record PracticeQuestionPublic(
        String id,
        String courseId,
        String type,
        String stem,
        JsonNode options,
        String difficulty
) {
}