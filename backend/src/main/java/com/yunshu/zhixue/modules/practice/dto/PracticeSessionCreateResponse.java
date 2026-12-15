package com.yunshu.zhixue.modules.practice.dto;

import java.util.List;
import java.util.Map;

public record PracticeSessionCreateResponse(
        PracticeSessionView session,
        List<String> warnings,
        Map<String, Integer> composition
) {
}