package com.yunshu.zhixue.modules.practice.dto;

import java.time.OffsetDateTime;

public record SavePracticeAnswersResponse(
        int savedCount,
        OffsetDateTime savedAt
) {
}