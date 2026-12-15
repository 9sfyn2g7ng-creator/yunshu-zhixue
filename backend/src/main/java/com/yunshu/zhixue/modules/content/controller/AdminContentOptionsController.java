package com.yunshu.zhixue.modules.content.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.modules.content.dto.ContentOptionsResponse;
import com.yunshu.zhixue.modules.content.service.ContentOptionsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台内容 - 选项")
@RestController
@RequestMapping("/api/v1/admin/content")
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
public class AdminContentOptionsController {

    private final ContentOptionsService optionsService;

    @Operation(summary = "方向 / 阶段 / 课程选项")
    @GetMapping("/options")
    public ApiResponse<ContentOptionsResponse> options() {
        return ApiResponse.ok(optionsService.options());
    }
}