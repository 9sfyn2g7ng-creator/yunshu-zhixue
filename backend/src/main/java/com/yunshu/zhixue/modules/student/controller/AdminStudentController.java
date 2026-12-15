package com.yunshu.zhixue.modules.student.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.identity.dto.AdminPasswordResetRequest;
import com.yunshu.zhixue.modules.identity.dto.FileAssetResponse;
import com.yunshu.zhixue.modules.student.dto.AdminStudentDetailResponse;
import com.yunshu.zhixue.modules.student.dto.AdminStudentQuery;
import com.yunshu.zhixue.modules.student.dto.AdminStudentStatsResponse;
import com.yunshu.zhixue.modules.student.dto.AdminStudentSummaryResponse;
import com.yunshu.zhixue.modules.student.dto.InterviewSessionResponse;
import com.yunshu.zhixue.modules.student.dto.LearningRecordResponse;
import com.yunshu.zhixue.modules.student.dto.PracticeSessionResponse;
import com.yunshu.zhixue.modules.student.service.AdminStudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台学员管理。客服可查看与重置密码；禁用 / 启用仅超级管理员。
 */
@Tag(name = "后台学员管理")
@RestController
@RequestMapping("/api/v1/admin/students")
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CUSTOMER_SERVICE')")
public class AdminStudentController {

    private final AdminStudentService adminStudentService;

    @Operation(summary = "学员列表")
    @GetMapping
    public ApiResponse<List<AdminStudentSummaryResponse>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize) {
        PageResult<AdminStudentSummaryResponse> result = adminStudentService.list(
                new AdminStudentQuery(keyword, status, page, pageSize));
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "导出学员列表（CSV，按当前筛选条件导出全部匹配行）")
    @GetMapping("/export")
    public ApiResponse<FileAssetResponse> export(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest request) {
        FileAssetResponse file = adminStudentService.export(
                new AdminStudentQuery(keyword, status, 1, 20), principal, request);
        return ApiResponse.ok(file);
    }

    @Operation(summary = "学员状态统计")
    @GetMapping("/stats")
    public ApiResponse<AdminStudentStatsResponse> stats() {
        return ApiResponse.ok(adminStudentService.stats());
    }

    @Operation(summary = "学员详情")
    @GetMapping("/{id}")
    public ApiResponse<AdminStudentDetailResponse> detail(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(adminStudentService.detail(id, principal));
    }

    @Operation(summary = "学员学习记录")
    @GetMapping("/{id}/learning-records")
    public ApiResponse<List<LearningRecordResponse>> learningRecords(
            @PathVariable Long id,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize) {
        PageResult<LearningRecordResponse> result = adminStudentService.learningRecords(
                id, status, page, pageSize);
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "学员刷题记录概览")
    @GetMapping("/{id}/practice-sessions")
    public ApiResponse<List<PracticeSessionResponse>> practiceSessions(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize) {
        PageResult<PracticeSessionResponse> result = adminStudentService.practiceSessions(
                id, page, pageSize);
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "学员面试记录概览")
    @GetMapping("/{id}/interview-sessions")
    public ApiResponse<List<InterviewSessionResponse>> interviewSessions(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize) {
        PageResult<InterviewSessionResponse> result = adminStudentService.interviewSessions(
                id, page, pageSize);
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "禁用学员")
    @PostMapping("/{id}/disable")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_SUPER_ADMIN')")
    public ResponseEntity<Void> disable(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest request) {
        adminStudentService.disable(id, principal, request);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "启用学员")
    @PostMapping("/{id}/enable")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_SUPER_ADMIN')")
    public ResponseEntity<Void> enable(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest request) {
        adminStudentService.enable(id, principal, request);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "重置学员密码")
    @PostMapping("/{id}/reset-password")
    public ResponseEntity<Void> resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody AdminPasswordResetRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        adminStudentService.resetPassword(id, request, principal, httpRequest);
        return ResponseEntity.noContent().build();
    }
}