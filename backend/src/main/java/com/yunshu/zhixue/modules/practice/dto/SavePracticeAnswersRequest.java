package com.yunshu.zhixue.modules.practice.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

/**
 * 手动保存本轮全部作答；只提交已作答题目。
 */
public record SavePracticeAnswersRequest(
        List<AnswerItem> answers,
        Integer currentIndex
) {

    public record AnswerItem(Long questionId, JsonNode answerValue) {
    }
}