package com.yunshu.zhixue.modules.question.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.question.dto.ParsedQuestionResponse;
import com.yunshu.zhixue.modules.question.dto.QuestionParseTextRequest;
import com.yunshu.zhixue.modules.question.dto.QuestionQuery;
import com.yunshu.zhixue.modules.question.dto.QuestionRequest;
import com.yunshu.zhixue.modules.question.dto.QuestionResponse;
import com.yunshu.zhixue.modules.question.dto.ReviewRequest;
import com.yunshu.zhixue.modules.question.dto.StatusResponse;
import com.yunshu.zhixue.modules.question.service.PracticeQuestionParseService;
import com.yunshu.zhixue.modules.question.service.PracticeQuestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "后台刷题题库")
@RestController
@RequestMapping("/api/v1/admin/questions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
public class AdminQuestionController {

    private final PracticeQuestionService practiceQuestionService;
    private final PracticeQuestionParseService practiceQuestionParseService;

    @Operation(summary = "刷题题目列表")
    @GetMapping
    public ApiResponse<List<QuestionResponse>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(name = "course_id", required = false) Long courseId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize) {
        PageResult<QuestionResponse> result = practiceQuestionService.list(
                new QuestionQuery(keyword, type, status, courseId, page, pageSize));
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "刷题题目详情")
    @GetMapping("/{id}")
    public ApiResponse<QuestionResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok(practiceQuestionService.detail(id));
    }

    @Operation(summary = "一键识别题目（粘贴文本）")
    @PostMapping("/parse-text")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<ParsedQuestionResponse> parseText(
            @Valid @RequestBody QuestionParseTextRequest request) {
        return ApiResponse.ok(practiceQuestionParseService.parseText(request.text()));
    }

    @Operation(summary = "一键识别题目（上传截图）")
    @PostMapping(value = "/parse-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<ParsedQuestionResponse> parseImage(
            @RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(practiceQuestionParseService.parseImage(file));
    }

    @Operation(summary = "新建刷题题目")
    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ResponseEntity<ApiResponse<QuestionResponse>> create(
            @Valid @RequestBody QuestionRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        QuestionResponse response = practiceQuestionService.create(request, principal, httpRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @Operation(summary = "编辑刷题题目")
    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<QuestionResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody QuestionRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(practiceQuestionService.update(id, request, principal, httpRequest));
    }

    @Operation(summary = "提交审核")
    @PostMapping("/{id}/submit-review")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> submitReview(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(practiceQuestionService.submitReview(id, principal, httpRequest));
    }

    @Operation(summary = "审核题目")
    @PostMapping("/{id}/review")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_SUPER_ADMIN')")
    public ApiResponse<StatusResponse> review(
            @PathVariable Long id,
            @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(practiceQuestionService.review(id, request, principal, httpRequest));
    }

    @Operation(summary = "上架题目（审核通过后）")
    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> publish(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(practiceQuestionService.publish(id, principal, httpRequest));
    }

    @Operation(summary = "下架题目")
    @PostMapping("/{id}/offline")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
    public ApiResponse<StatusResponse> offline(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(practiceQuestionService.offline(id, principal, httpRequest));
    }
}