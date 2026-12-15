package com.yunshu.zhixue.modules.content.dto;

import jakarta.validation.constraints.Size;

import java.util.List;

public record RecommendedCoursesUpdateRequest(
        @Size(max = 20, message = "首页推荐课程最多 20 门")
        List<Long> courseIds
) {
}