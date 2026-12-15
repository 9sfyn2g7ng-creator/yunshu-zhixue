package com.yunshu.zhixue.modules.learning.dto;

import java.time.OffsetDateTime;

public record CourseNoteResponse(
        StudentCourseCard course,
        String content,
        Integer page,
        OffsetDateTime updatedAt
) {
}