package com.yunshu.zhixue.modules.system.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.modules.system.dto.PublicSystemSettingsResponse;
import com.yunshu.zhixue.modules.system.service.SystemSettingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "公开系统设置")
@RestController
@RequestMapping("/api/v1/system-settings")
@RequiredArgsConstructor
public class PublicSystemSettingController {

    private final SystemSettingService systemSettingService;

    @Operation(summary = "公开平台信息（登录页 / 布局使用）")
    @GetMapping("/public")
    public ApiResponse<PublicSystemSettingsResponse> publicSettings() {
        return ApiResponse.ok(systemSettingService.publicSettings());
    }
}