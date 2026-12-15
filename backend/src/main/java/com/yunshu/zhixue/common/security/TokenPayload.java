package com.yunshu.zhixue.common.security;

import java.time.Instant;

public record TokenPayload(Long userId, String scope, String role, String type, String jti, Instant issuedAt,
                           Instant expiresAt) {
}