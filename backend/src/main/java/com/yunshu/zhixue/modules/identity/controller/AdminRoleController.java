package com.yunshu.zhixue.modules.identity.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.modules.identity.dto.AdminRoleResponse;
import com.yunshu.zhixue.modules.identity.service.AdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "后台角色")
@RestController
@RequestMapping("/api/v1/admin/roles")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ROLE_ADMIN_SUPER_ADMIN')")
public class AdminRoleController {

    private final AdminUserService adminUserService;

    @Operation(summary = "固定角色列表")
    @GetMapping
    public ApiResponse<List<AdminRoleResponse>> list() {
        return ApiResponse.ok(adminUserService.roles());
    }
}