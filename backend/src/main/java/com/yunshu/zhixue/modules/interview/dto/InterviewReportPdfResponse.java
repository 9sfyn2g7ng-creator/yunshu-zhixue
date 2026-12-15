package com.yunshu.zhixue.modules.interview.dto;

import java.time.OffsetDateTime;

public record InterviewReportPdfResponse(
        String fileId,
        String downloadUrl,
        OffsetDateTime expiresAt
) {
}