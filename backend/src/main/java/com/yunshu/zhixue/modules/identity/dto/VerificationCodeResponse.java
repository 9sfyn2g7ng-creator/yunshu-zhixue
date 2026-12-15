package com.yunshu.zhixue.modules.identity.dto;

public record VerificationCodeResponse(int expiresIn, int retryAfter) {
}