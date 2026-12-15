package com.yunshu.zhixue.modules.learning.dto;

import jakarta.validation.constraints.NotNull;

public record LearningRecordUpdateRequest(
        @NotNull(message = "completed 不能为空")
        Boolean completed
) {
}