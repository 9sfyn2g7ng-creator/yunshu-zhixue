package com.yunshu.zhixue.modules.system.dto;

public record SystemSettingsResponse(
        String platformName,
        int verificationCodeTtlSeconds,
        int verificationCodeResendSeconds,
        int verificationCodeDailyLimit,
        int loginFailLimit,
        int loginFailWindowMinutes,
        String timezone,
        String fileStorage,
        int passwordMinLength,
        int passwordMaxLength,
        int operationLogRetentionDays
) {
}