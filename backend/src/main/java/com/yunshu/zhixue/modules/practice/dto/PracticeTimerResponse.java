package com.yunshu.zhixue.modules.practice.dto;

import java.time.OffsetDateTime;

public record PracticeTimerResponse(
        String timerState,
        long elapsedMs,
        OffsetDateTime lastResumedAt,
        OffsetDateTime expiresAt,
        OffsetDateTime serverTime
) {
}