package com.yunshu.zhixue.modules.content.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.content.dto.RecommendedCoursesResponse;
import com.yunshu.zhixue.modules.content.dto.RecommendedCoursesUpdateRequest;
import com.yunshu.zhixue.modules.content.service.RecommendedCourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台内容 - 首页推荐")
@RestController
@RequestMapping("/api/v1/admin/recommended-courses")
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
public class AdminRecommendedCourseController {

    private final RecommendedCourseService recommendedCourseService;

    @Operation(summary = "查看首页推荐课程")
    @GetMapping
    public ApiResponse<RecommendedCoursesResponse> get() {
        return ApiResponse.ok(recommendedCourseService.get());
    }

    @Operation(summary = "替换首页推荐课程")
    @PutMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<RecommendedCoursesResponse> update(
            @Valid @RequestBody RecommendedCoursesUpdateRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(recommendedCourseService.update(request, principal, httpRequest));
    }
}