package com.yunshu.zhixue.modules.system.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.system.dto.SystemSettingsResponse;
import com.yunshu.zhixue.modules.system.dto.SystemSettingsUpdateRequest;
import com.yunshu.zhixue.modules.system.service.SystemSettingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台系统设置")
@RestController
@RequestMapping("/api/v1/admin/system-settings")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ROLE_ADMIN_SUPER_ADMIN')")
public class AdminSystemSettingController {

    private final SystemSettingService systemSettingService;

    @Operation(summary = "系统设置")
    @GetMapping
    public ApiResponse<SystemSettingsResponse> get() {
        return ApiResponse.ok(systemSettingService.settings());
    }

    @Operation(summary = "保存系统设置")
    @PatchMapping
    public ApiResponse<SystemSettingsResponse> update(
            @Valid @RequestBody SystemSettingsUpdateRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(systemSettingService.update(request, principal, httpRequest));
    }
}