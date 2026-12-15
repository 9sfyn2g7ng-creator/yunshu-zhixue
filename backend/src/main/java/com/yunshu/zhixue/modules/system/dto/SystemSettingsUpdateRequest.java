package com.yunshu.zhixue.modules.system.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SystemSettingsUpdateRequest(
        @NotBlank(message = "平台名称不能为空")
        @Size(max = 50, message = "平台名称不能超过 50 字符")
        String platformName,

        @NotNull(message = "验证码有效期不能为空")
        @Min(value = 60, message = "验证码有效期不能少于 60 秒")
        @Max(value = 900, message = "验证码有效期不能超过 900 秒")
        Integer verificationCodeTtlSeconds,

        @NotNull(message = "验证码重发间隔不能为空")
        @Min(value = 30, message = "验证码重发间隔不能少于 30 秒")
        @Max(value = 600, message = "验证码重发间隔不能超过 600 秒")
        Integer verificationCodeResendSeconds,

        @NotNull(message = "单日验证码上限不能为空")
        @Min(value = 1, message = "单日验证码上限不能少于 1 次")
        @Max(value = 100, message = "单日验证码上限不能超过 100 次")
        Integer verificationCodeDailyLimit,

        @NotNull(message = "登录失败次数上限不能为空")
        @Min(value = 1, message = "登录失败次数上限不能少于 1 次")
        @Max(value = 100, message = "登录失败次数上限不能超过 100 次")
        Integer loginFailLimit,

        @NotNull(message = "登录失败统计窗口不能为空")
        @Min(value = 1, message = "登录失败统计窗口不能少于 1 分钟")
        @Max(value = 60, message = "登录失败统计窗口不能超过 60 分钟")
        Integer loginFailWindowMinutes
) {
}