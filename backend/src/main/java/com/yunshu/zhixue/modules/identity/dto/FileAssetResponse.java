package com.yunshu.zhixue.modules.identity.dto;

import java.time.OffsetDateTime;

public record FileAssetResponse(
        String id,
        String category,
        String originalName,
        String mimeType,
        long sizeBytes,
        String accessScope,
        String signedUrl,
        OffsetDateTime expiresAt
) {
}