package com.yunshu.zhixue.modules.practice.dto;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * answer_value 省略时只更新当前题号，便于前端在翻页时保存进度。
 */
public record SaveAnswerRequest(
        JsonNode answerValue,
        Integer currentIndex
) {
}