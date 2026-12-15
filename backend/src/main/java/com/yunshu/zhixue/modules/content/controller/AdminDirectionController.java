package com.yunshu.zhixue.modules.content.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.content.dto.DirectionQuery;
import com.yunshu.zhixue.modules.content.dto.DirectionRequest;
import com.yunshu.zhixue.modules.content.dto.DirectionResponse;
import com.yunshu.zhixue.modules.content.dto.OrderRequest;
import com.yunshu.zhixue.modules.content.dto.ReviewRequest;
import com.yunshu.zhixue.modules.content.dto.StatusResponse;
import com.yunshu.zhixue.modules.content.service.DirectionService;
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

@Tag(name = "后台内容 - 方向")
@RestController
@RequestMapping("/api/v1/admin/learning-directions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
public class AdminDirectionController {

    private final DirectionService directionService;

    @Operation(summary = "方向列表")
    @GetMapping
    public ApiResponse<List<DirectionResponse>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize) {
        PageResult<DirectionResponse> result = directionService.list(
                new DirectionQuery(keyword, status, page, pageSize));
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "方向详情")
    @GetMapping("/{id}")
    public ApiResponse<DirectionResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok(directionService.detail(id));
    }

    @Operation(summary = "新建方向")
    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ResponseEntity<ApiResponse<DirectionResponse>> create(
            @Valid @RequestBody DirectionRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
                directionService.create(request, principal, httpRequest)));
    }

    @Operation(summary = "编辑方向")
    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<DirectionResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody DirectionRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(directionService.update(id, request, principal, httpRequest));
    }

    @Operation(summary = "提交审核")
    @PostMapping("/{id}/submit-review")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> submitReview(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(directionService.submitReview(id, principal, httpRequest));
    }

    @Operation(summary = "审核方向")
    @PostMapping("/{id}/review")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_SUPER_ADMIN')")
    public ApiResponse<StatusResponse> review(
            @PathVariable Long id,
            @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(directionService.review(id, request, principal, httpRequest));
    }

    @Operation(summary = "上架方向（审核通过后）")
    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> publish(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(directionService.publish(id, principal, httpRequest));
    }

    @Operation(summary = "下架方向")
    @PostMapping("/{id}/offline")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> offline(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(directionService.offline(id, principal, httpRequest));
    }

    @Operation(summary = "批量排序")
    @PatchMapping("/order")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ResponseEntity<Void> order(
            @Valid @RequestBody OrderRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        directionService.order(request, principal, httpRequest);
        return ResponseEntity.noContent().build();
    }
}