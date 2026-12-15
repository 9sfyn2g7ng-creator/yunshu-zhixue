package com.yunshu.zhixue.modules.learning.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.learning.dto.StudentDirectionDetailResponse;
import com.yunshu.zhixue.modules.learning.dto.StudentDirectionSummaryResponse;
import com.yunshu.zhixue.modules.learning.service.StudentCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "学员学习目录")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class StudentCatalogController {

    private final StudentCatalogService catalogService;

    @Operation(summary = "学习方向列表")
    @GetMapping("/learning-directions")
    public ApiResponse<List<StudentDirectionSummaryResponse>> directions(
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(catalogService.directions(principal.id()));
    }

    @Operation(summary = "方向详情（阶段 + 课程）")
    @GetMapping("/learning-directions/{id}")
    public ApiResponse<StudentDirectionDetailResponse> directionDetail(
            @PathVariable Long id,
            @RequestParam(name = "include_progress", defaultValue = "true") boolean includeProgress,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(catalogService.directionDetail(
                principal.id(), id, includeProgress));
    }
}