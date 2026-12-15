package com.yunshu.zhixue.modules.practice.dto;

import java.time.OffsetDateTime;

public record PracticeSubmitResponse(
        String resultId,
        String status,
        String gradingStatus,
        OffsetDateTime submittedAt
) {
}