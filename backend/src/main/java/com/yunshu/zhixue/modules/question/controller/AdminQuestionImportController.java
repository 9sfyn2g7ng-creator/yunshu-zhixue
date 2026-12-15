package com.yunshu.zhixue.modules.question.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.platform.imports.dto.DownloadLinkResponse;
import com.yunshu.zhixue.modules.platform.imports.dto.ImportBatchResponse;
import com.yunshu.zhixue.modules.platform.imports.dto.ImportErrorRowResponse;
import com.yunshu.zhixue.modules.platform.imports.dto.ImportRequest;
import com.yunshu.zhixue.modules.platform.imports.dto.ImportResultResponse;
import com.yunshu.zhixue.modules.question.service.QuestionImportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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

import java.nio.charset.StandardCharsets;
import java.util.List;

@Tag(name = "后台题库导入")
@RestController
@RequestMapping("/api/v1/admin/imports")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ROLE_ADMIN_CONTENT_OPERATOR')")
public class AdminQuestionImportController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final QuestionImportService importService;

    @Operation(summary = "下载刷题题库导入模板")
    @GetMapping("/questions/template")
    public ResponseEntity<byte[]> practiceTemplate() {
        return xlsx(importService.template(QuestionImportService.TYPE_QUESTION),
                "刷题题库导入模板.xlsx");
    }

    @Operation(summary = "下载面试题库导入模板")
    @GetMapping("/interview-questions/template")
    public ResponseEntity<byte[]> interviewTemplate() {
        return xlsx(importService.template(QuestionImportService.TYPE_INTERVIEW_QUESTION),
                "面试题库导入模板.xlsx");
    }

    @Operation(summary = "导入刷题题目（同步）")
    @PostMapping("/questions")
    public ApiResponse<ImportResultResponse> importQuestions(
            @Valid @RequestBody ImportRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(importService.importFile(
                QuestionImportService.TYPE_QUESTION, request.fileId(), principal, httpRequest));
    }

    @Operation(summary = "导入面试题目（同步）")
    @PostMapping("/interview-questions")
    public ApiResponse<ImportResultResponse> importInterviewQuestions(
            @Valid @RequestBody ImportRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        return ApiResponse.ok(importService.importFile(
                QuestionImportService.TYPE_INTERVIEW_QUESTION, request.fileId(), principal, httpRequest));
    }

    @Operation(summary = "导入批次状态")
    @GetMapping("/{id}")
    public ApiResponse<ImportBatchResponse> batch(@PathVariable Long id) {
        return ApiResponse.ok(importService.getBatch(id));
    }

    @Operation(summary = "导入错误行")
    @GetMapping("/{id}/errors")
    public ApiResponse<List<ImportErrorRowResponse>> errors(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize) {
        PageResult<ImportErrorRowResponse> result = importService.errors(id, page, pageSize);
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "导入错误报告下载链接")
    @GetMapping("/{id}/error-report")
    public ApiResponse<DownloadLinkResponse> errorReport(@PathVariable Long id) {
        return ApiResponse.ok(importService.errorReport(id));
    }

    private ResponseEntity<byte[]> xlsx(byte[] content, String filename) {
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(filename, StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(XLSX)
                .body(content);
    }
}