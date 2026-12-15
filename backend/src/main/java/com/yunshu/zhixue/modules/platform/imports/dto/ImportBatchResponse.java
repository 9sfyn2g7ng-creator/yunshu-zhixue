package com.yunshu.zhixue.modules.platform.imports.dto;

import java.time.OffsetDateTime;

public record ImportBatchResponse(
        String id,
        String importType,
        String status,
        long totalRows,
        long successRows,
        long errorRows,
        String errorReportFileId,
        String errorReportUrl,
        String message,
        OffsetDateTime startedAt,
        OffsetDateTime finishedAt
) {
}