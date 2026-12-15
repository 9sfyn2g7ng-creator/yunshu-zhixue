package com.yunshu.zhixue.modules.identity.dto;

public record AdminSessionResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        AdminProfileResponse admin
) {
}