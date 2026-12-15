package com.yunshu.zhixue.modules.analytics.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.analytics.dto.DashboardQuery;
import com.yunshu.zhixue.modules.analytics.dto.DashboardSummaryResponse;
import com.yunshu.zhixue.modules.analytics.dto.DashboardTrendResponse;
import com.yunshu.zhixue.modules.analytics.service.DashboardService;
import com.yunshu.zhixue.modules.identity.dto.FileAssetResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "后台数据看板")
@RestController
@RequestMapping("/api/v1/admin/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
public class AdminDashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "看板汇总")
    @GetMapping("/summary")
    public ApiResponse<DashboardSummaryResponse> summary(
            @RequestParam(name = "date_from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(name = "date_to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(name = "direction_id", required = false) Long directionId,
            @RequestParam(name = "stage_id", required = false) Long stageId) {
        return ApiResponse.ok(dashboardService.summary(
                new DashboardQuery(dateFrom, dateTo, directionId, stageId)));
    }

    @Operation(summary = "看板趋势")
    @GetMapping("/trends")
    public ApiResponse<DashboardTrendResponse> trends(
            @RequestParam(name = "date_from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(name = "date_to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(name = "direction_id", required = false) Long directionId,
            @RequestParam(name = "stage_id", required = false) Long stageId,
            @RequestParam(defaultValue = "active_users") String metric,
            @RequestParam(defaultValue = "day") String granularity) {
        if (!"day".equals(granularity)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "一期只支持按日趋势");
        }
        return ApiResponse.ok(dashboardService.trends(
                new DashboardQuery(dateFrom, dateTo, directionId, stageId), metric));
    }

    @Operation(summary = "导出看板 CSV")
    @GetMapping("/export")
    public ApiResponse<FileAssetResponse> export(
            @RequestParam(name = "date_from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(name = "date_to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(name = "direction_id", required = false) Long directionId,
            @RequestParam(name = "stage_id", required = false) Long stageId,
            @RequestParam(defaultValue = "csv") String format,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest request) {
        if (!"csv".equals(format)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "一期只支持 CSV 导出");
        }
        return ApiResponse.ok(dashboardService.export(
                new DashboardQuery(dateFrom, dateTo, directionId, stageId), principal, request));
    }
}