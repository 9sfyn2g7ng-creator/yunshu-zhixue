package com.yunshu.zhixue.modules.content.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.content.dto.BilibiliPreviewRequest;
import com.yunshu.zhixue.modules.content.dto.BilibiliPreviewResponse;
import com.yunshu.zhixue.modules.content.dto.CourseQuery;
import com.yunshu.zhixue.modules.content.dto.CourseRequest;
import com.yunshu.zhixue.modules.content.dto.CourseResponse;
import com.yunshu.zhixue.modules.content.dto.OrderRequest;
import com.yunshu.zhixue.modules.content.dto.ReviewRequest;
import com.yunshu.zhixue.modules.content.dto.StatusResponse;
import com.yunshu.zhixue.modules.content.service.BilibiliCourseService;
import com.yunshu.zhixue.modules.content.service.CourseService;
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

@Tag(name = "后台内容 - 课程")
@RestController
@RequestMapping("/api/v1/admin/courses")
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
public class AdminCourseController {

    private final CourseService courseService;
    private final BilibiliCourseService bilibiliCourseService;

    @Operation(summary = "课程列表")
    @GetMapping
    public ApiResponse<List<CourseResponse>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(name = "direction_id", required = false) Long directionId,
            @RequestParam(name = "stage_id", required = false) Long stageId,
            @RequestParam(required = false) String difficulty,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize) {
        PageResult<CourseResponse> result = courseService.list(new CourseQuery(
                keyword, status, directionId, stageId, difficulty, page, pageSize));
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "课程详情")
    @GetMapping("/{id}")
    public ApiResponse<CourseResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok(courseService.detail(id));
    }

    @Operation(summary = "读取 B 站视频信息（新增课程自动填充）")
    @PostMapping("/bilibili/preview")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<BilibiliPreviewResponse> previewBilibili(
            @Valid @RequestBody BilibiliPreviewRequest request,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(bilibiliCourseService.preview(request.url(), principal));
    }

    @Operation(summary = "新建课程")
    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ResponseEntity<ApiResponse<CourseResponse>> create(
            @Valid @RequestBody CourseRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
                courseService.create(request, principal, httpRequest)));
    }

    @Operation(summary = "编辑课程")
    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<CourseResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody CourseRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(courseService.update(id, request, principal, httpRequest));
    }

    @Operation(summary = "提交审核")
    @PostMapping("/{id}/submit-review")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> submitReview(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(courseService.submitReview(id, principal, httpRequest));
    }

    @Operation(summary = "审核课程")
    @PostMapping("/{id}/review")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_SUPER_ADMIN')")
    public ApiResponse<StatusResponse> review(
            @PathVariable Long id,
            @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(courseService.review(id, request, principal, httpRequest));
    }

    @Operation(summary = "上架课程（审核通过后）")
    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> publish(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(courseService.publish(id, principal, httpRequest));
    }

    @Operation(summary = "下架课程")
    @PostMapping("/{id}/offline")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> offline(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(courseService.offline(id, principal, httpRequest));
    }

    @Operation(summary = "批量排序")
    @PatchMapping("/order")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ResponseEntity<Void> order(
            @Valid @RequestBody OrderRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        courseService.order(request, principal, httpRequest);
        return ResponseEntity.noContent().build();
    }
}