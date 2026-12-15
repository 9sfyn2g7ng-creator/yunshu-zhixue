package com.yunshu.zhixue.modules.identity.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.identity.dto.CancelStudentAccountRequest;
import com.yunshu.zhixue.modules.identity.dto.StudentProfileResponse;
import com.yunshu.zhixue.modules.identity.dto.UpdateStudentProfileRequest;
import com.yunshu.zhixue.modules.identity.service.AuthService;
import com.yunshu.zhixue.modules.identity.service.StudentProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "我的")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class MeController {

    private final AuthService authService;
    private final StudentProfileService profileService;

    @Operation(summary = "当前学员资料")
    @GetMapping("/me")
    public ApiResponse<StudentProfileResponse> me(@AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(authService.me(principal.id()));
    }

    @Operation(summary = "修改当前学员资料（昵称 / 头像）")
    @PatchMapping("/me")
    public ApiResponse<StudentProfileResponse> updateMe(
            @Valid @RequestBody UpdateStudentProfileRequest request,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(profileService.updateProfile(
                principal.id(), request.nickname(), request.avatarFileId()));
    }

    @Operation(summary = "注销当前学员账号")
    @PostMapping("/me/cancel")
    public ResponseEntity<Void> cancelMe(
            @Valid @RequestBody CancelStudentAccountRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletResponse response) {
        profileService.cancelAccount(principal.id(), request.password(),
                request.confirmation(), response);
        return ResponseEntity.noContent().build();
    }
}