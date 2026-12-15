package com.yunshu.zhixue.modules.identity.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.modules.identity.dto.AdminLoginRequest;
import com.yunshu.zhixue.modules.identity.dto.AdminSessionResponse;
import com.yunshu.zhixue.modules.identity.dto.TokenResponse;
import com.yunshu.zhixue.modules.identity.service.AdminAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台认证")
@RestController
@RequestMapping("/api/v1/admin/auth")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    @Operation(summary = "后台登录")
    @PostMapping("/login")
    public ApiResponse<AdminSessionResponse> login(
            @Valid @RequestBody AdminLoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        return ApiResponse.ok(adminAuthService.login(request, httpRequest, httpResponse));
    }

    @Operation(summary = "刷新后台 Access Token")
    @PostMapping("/refresh")
    public ApiResponse<TokenResponse> refresh(HttpServletRequest request, HttpServletResponse response) {
        return ApiResponse.ok(adminAuthService.refresh(request, response));
    }

    @Operation(summary = "后台退出")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        adminAuthService.logout(request, response);
        return ResponseEntity.noContent().build();
    }
}