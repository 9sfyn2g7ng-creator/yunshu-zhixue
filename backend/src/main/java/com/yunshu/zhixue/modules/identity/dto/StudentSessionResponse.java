package com.yunshu.zhixue.modules.identity.dto;

public record StudentSessionResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        StudentProfileResponse student
) {
}