package com.yunshu.zhixue.modules.learning.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CourseViewRequest(
        @NotNull(message = "course_id 不能为空")
        Long courseId,

        @Positive(message = "page 必须大于 0")
        Integer page
) {
}