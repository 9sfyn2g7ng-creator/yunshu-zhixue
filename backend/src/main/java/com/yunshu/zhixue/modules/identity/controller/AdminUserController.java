package com.yunshu.zhixue.modules.identity.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.identity.dto.AdminPasswordResetRequest;
import com.yunshu.zhixue.modules.identity.dto.AdminUserCreateRequest;
import com.yunshu.zhixue.modules.identity.dto.AdminUserQuery;
import com.yunshu.zhixue.modules.identity.dto.AdminUserResponse;
import com.yunshu.zhixue.modules.identity.dto.AdminUserUpdateRequest;
import com.yunshu.zhixue.modules.identity.service.AdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "后台用户管理")
@RestController
@RequestMapping("/api/v1/admin/admin-users")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ROLE_ADMIN_SUPER_ADMIN')")
public class AdminUserController {

    private final AdminUserService adminUserService;

    @Operation(summary = "后台用户列表")
    @GetMapping
    public ApiResponse<List<AdminUserResponse>> list(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize) {
        PageResult<AdminUserResponse> result = adminUserService.list(
                new AdminUserQuery(role, status, page, pageSize));
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "创建后台用户")
    @PostMapping
    public ResponseEntity<ApiResponse<AdminUserResponse>> create(
            @Valid @RequestBody AdminUserCreateRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        AdminUserResponse response = adminUserService.create(request, principal, httpRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @Operation(summary = "编辑后台用户")
    @PatchMapping("/{id}")
    public ApiResponse<AdminUserResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody AdminUserUpdateRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(adminUserService.update(id, request, principal, httpRequest));
    }

    @Operation(summary = "停用后台用户")
    @PostMapping("/{id}/disable")
    public ResponseEntity<Void> disable(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        adminUserService.disable(id, principal, httpRequest);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "启用后台用户")
    @PostMapping("/{id}/enable")
    public ResponseEntity<Void> enable(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        adminUserService.enable(id, principal, httpRequest);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "重置后台用户密码")
    @PostMapping("/{id}/reset-password")
    public ResponseEntity<Void> resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody AdminPasswordResetRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        adminUserService.resetPassword(id, request, principal, httpRequest);
        return ResponseEntity.noContent().build();
    }
}