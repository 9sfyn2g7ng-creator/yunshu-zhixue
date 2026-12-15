package com.yunshu.zhixue.modules.platform.imports.dto;

import java.util.List;

public record ImportResultResponse(
        ImportBatchResponse batch,
        List<ImportErrorRowResponse> errors
) {
}