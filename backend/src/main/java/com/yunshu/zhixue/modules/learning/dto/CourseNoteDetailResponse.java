package com.yunshu.zhixue.modules.learning.dto;

import java.time.OffsetDateTime;

public record CourseNoteDetailResponse(
        String content,
        Integer page,
        OffsetDateTime updatedAt
) {
}