package com.yunshu.zhixue.modules.practice.mapper.row;

import lombok.Data;

/**
 * 组题候选题目；只保留抽题需要的字段，避免把答案带进抽题流程。
 */
@Data
public class QuestionCandidateRow {
    private Long id;
    private Long courseId;
    private String type;
    private String difficulty;
}