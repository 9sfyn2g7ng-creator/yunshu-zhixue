package com.yunshu.zhixue.modules.identity.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.modules.identity.dto.LoginRequest;
import com.yunshu.zhixue.modules.identity.dto.PasswordResetRequest;
import com.yunshu.zhixue.modules.identity.dto.RegisterRequest;
import com.yunshu.zhixue.modules.identity.dto.StudentSessionResponse;
import com.yunshu.zhixue.modules.identity.dto.TokenResponse;
import com.yunshu.zhixue.modules.identity.dto.VerificationCodeRequest;
import com.yunshu.zhixue.modules.identity.dto.VerificationCodeResponse;
import com.yunshu.zhixue.modules.identity.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "学员认证")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "发送注册 / 登录 / 重置密码验证码")
    @PostMapping("/verification-codes")
    public ApiResponse<VerificationCodeResponse> sendVerificationCode(
            @Valid @RequestBody VerificationCodeRequest request) {
        return ApiResponse.ok(authService.sendVerificationCode(request));
    }

    @Operation(summary = "注册并自动登录")
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<StudentSessionResponse>> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        StudentSessionResponse session = authService.register(request, httpRequest, httpResponse);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(session));
    }

    @Operation(summary = "学员登录（密码 / 验证码）")
    @PostMapping("/login")
    public ApiResponse<StudentSessionResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        return ApiResponse.ok(authService.login(request, httpRequest, httpResponse));
    }

    @Operation(summary = "刷新 Access Token（轮换 Refresh Cookie）")
    @PostMapping("/refresh")
    public ApiResponse<TokenResponse> refresh(HttpServletRequest request, HttpServletResponse response) {
        return ApiResponse.ok(authService.refresh(request, response));
    }

    @Operation(summary = "退出当前学员会话")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        authService.logout(request, response);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "验证码重置密码")
    @PostMapping("/password-reset")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody PasswordResetRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.noContent().build();
    }
}