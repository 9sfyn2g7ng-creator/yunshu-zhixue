package com.yunshu.zhixue.modules.practice.dto;

import java.util.List;

/**
 * 创建练习 / 模考 / 错题重练。
 */
public record CreatePracticeSessionRequest(
        String mode,
        Long scopeId,
        Integer count,
        String order,
        List<Long> questionIds,
        Long sourceSessionId
) {
}