package com.yunshu.zhixue.modules.question.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.question.dto.InterviewQuestionQuery;
import com.yunshu.zhixue.modules.question.dto.InterviewQuestionRequest;
import com.yunshu.zhixue.modules.question.dto.InterviewQuestionResponse;
import com.yunshu.zhixue.modules.question.dto.ReviewRequest;
import com.yunshu.zhixue.modules.question.dto.StatusResponse;
import com.yunshu.zhixue.modules.question.service.InterviewQuestionService;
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

@Tag(name = "后台面试题库")
@RestController
@RequestMapping("/api/v1/admin/interview-questions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
public class AdminInterviewQuestionController {

    private final InterviewQuestionService interviewQuestionService;

    @Operation(summary = "面试题目列表")
    @GetMapping
    public ApiResponse<List<InterviewQuestionResponse>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(name = "direction_id", required = false) Long directionId,
            @RequestParam(required = false) String difficulty,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize) {
        PageResult<InterviewQuestionResponse> result = interviewQuestionService.list(
                new InterviewQuestionQuery(keyword, status, directionId, difficulty, page, pageSize));
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "面试题目详情")
    @GetMapping("/{id}")
    public ApiResponse<InterviewQuestionResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok(interviewQuestionService.detail(id));
    }

    @Operation(summary = "新建面试题目")
    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ResponseEntity<ApiResponse<InterviewQuestionResponse>> create(
            @Valid @RequestBody InterviewQuestionRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        InterviewQuestionResponse response = interviewQuestionService.create(
                request, principal, httpRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @Operation(summary = "编辑面试题目")
    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<InterviewQuestionResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody InterviewQuestionRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(interviewQuestionService.update(id, request, principal, httpRequest));
    }

    @Operation(summary = "提交审核")
    @PostMapping("/{id}/submit-review")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> submitReview(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(interviewQuestionService.submitReview(id, principal, httpRequest));
    }

    @Operation(summary = "审核题目")
    @PostMapping("/{id}/review")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_SUPER_ADMIN')")
    public ApiResponse<StatusResponse> review(
            @PathVariable Long id,
            @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(interviewQuestionService.review(id, request, principal, httpRequest));
    }

    @Operation(summary = "上架题目（审核通过后）")
    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> publish(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(interviewQuestionService.publish(id, principal, httpRequest));
    }

    @Operation(summary = "下架题目")
    @PostMapping("/{id}/offline")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> offline(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(interviewQuestionService.offline(id, principal, httpRequest));
    }
}