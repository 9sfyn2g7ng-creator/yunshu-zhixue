package com.yunshu.zhixue.modules.platform.imports.dto;

import java.time.OffsetDateTime;

public record DownloadLinkResponse(
        String fileId,
        String signedUrl,
        OffsetDateTime expiresAt
) {
}