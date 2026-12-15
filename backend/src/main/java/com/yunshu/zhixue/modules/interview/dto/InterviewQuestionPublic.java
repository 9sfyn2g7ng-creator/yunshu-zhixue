package com.yunshu.zhixue.modules.interview.dto;

/**
 * 面试进行中的题目视图，不包含参考答案与追问提示。
 */
public record InterviewQuestionPublic(
        String id,
        String questionText,
        String difficulty,
        String position,
        String round,
        String type,
        String parentId
) {
}