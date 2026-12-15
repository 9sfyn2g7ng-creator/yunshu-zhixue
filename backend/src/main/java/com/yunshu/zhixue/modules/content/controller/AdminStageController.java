package com.yunshu.zhixue.modules.content.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.content.dto.OrderRequest;
import com.yunshu.zhixue.modules.content.dto.ReviewRequest;
import com.yunshu.zhixue.modules.content.dto.StageQuery;
import com.yunshu.zhixue.modules.content.dto.StageRequest;
import com.yunshu.zhixue.modules.content.dto.StageResponse;
import com.yunshu.zhixue.modules.content.dto.StatusResponse;
import com.yunshu.zhixue.modules.content.service.StageService;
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

@Tag(name = "后台内容 - 阶段")
@RestController
@RequestMapping("/api/v1/admin/learning-stages")
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
public class AdminStageController {

    private final StageService stageService;

    @Operation(summary = "阶段列表")
    @GetMapping
    public ApiResponse<List<StageResponse>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(name = "direction_id", required = false) Long directionId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize) {
        PageResult<StageResponse> result = stageService.list(
                new StageQuery(keyword, status, directionId, page, pageSize));
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "阶段详情")
    @GetMapping("/{id}")
    public ApiResponse<StageResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok(stageService.detail(id));
    }

    @Operation(summary = "新建阶段")
    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ResponseEntity<ApiResponse<StageResponse>> create(
            @Valid @RequestBody StageRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
                stageService.create(request, principal, httpRequest)));
    }

    @Operation(summary = "编辑阶段")
    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StageResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody StageRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(stageService.update(id, request, principal, httpRequest));
    }

    @Operation(summary = "提交审核")
    @PostMapping("/{id}/submit-review")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> submitReview(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(stageService.submitReview(id, principal, httpRequest));
    }

    @Operation(summary = "审核阶段")
    @PostMapping("/{id}/review")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_SUPER_ADMIN')")
    public ApiResponse<StatusResponse> review(
            @PathVariable Long id,
            @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(stageService.review(id, request, principal, httpRequest));
    }

    @Operation(summary = "上架阶段（审核通过后）")
    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> publish(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(stageService.publish(id, principal, httpRequest));
    }

    @Operation(summary = "下架阶段")
    @PostMapping("/{id}/offline")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> offline(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(stageService.offline(id, principal, httpRequest));
    }

    @Operation(summary = "批量排序")
    @PatchMapping("/order")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ResponseEntity<Void> order(
            @Valid @RequestBody OrderRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        stageService.order(request, principal, httpRequest);
        return ResponseEntity.noContent().build();
    }
}