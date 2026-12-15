package com.yunshu.zhixue.modules.interview.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.interview.dto.CreateInterviewSessionRequest;
import com.yunshu.zhixue.modules.interview.dto.FollowUpAnswerRequest;
import com.yunshu.zhixue.modules.interview.dto.InterviewAnswerSubmitResponse;
import com.yunshu.zhixue.modules.interview.dto.InterviewNextResponse;
import com.yunshu.zhixue.modules.interview.dto.InterviewReportPdfResponse;
import com.yunshu.zhixue.modules.interview.dto.InterviewReportStatusResponse;
import com.yunshu.zhixue.modules.interview.dto.InterviewSessionCreateResponse;
import com.yunshu.zhixue.modules.interview.dto.InterviewSessionSummaryResponse;
import com.yunshu.zhixue.modules.interview.dto.InterviewSessionView;
import com.yunshu.zhixue.modules.interview.dto.InterviewSubmitResponse;
import com.yunshu.zhixue.modules.interview.dto.SubmitInterviewAnswerRequest;
import com.yunshu.zhixue.modules.interview.service.InterviewAssemblyService;
import com.yunshu.zhixue.modules.interview.service.InterviewReportGenerator;
import com.yunshu.zhixue.modules.interview.service.InterviewReportPdfService;
import com.yunshu.zhixue.modules.interview.service.InterviewSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "学员 AI 面试")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class StudentInterviewController {

    private final InterviewAssemblyService assemblyService;
    private final InterviewSessionService sessionService;
    private final InterviewReportGenerator reportGenerator;
    private final InterviewReportPdfService reportPdfService;

    @Operation(summary = "创建面试")
    @PostMapping("/interview-sessions")
    public ResponseEntity<ApiResponse<InterviewSessionCreateResponse>> create(
            @RequestBody CreateInterviewSessionRequest request,
            @AuthenticationPrincipal AuthPrincipal principal) {
        InterviewAssemblyService.CreateResult result = assemblyService.create(principal.id(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(result.response()));
    }

    @Operation(summary = "我的面试记录")
    @GetMapping("/interview-sessions")
    public ApiResponse<List<InterviewSessionSummaryResponse>> list(
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "direction_id", required = false) Long directionId,
            @RequestParam(name = "page", defaultValue = "1") Integer page,
            @RequestParam(name = "page_size", defaultValue = "10") Integer pageSize,
            @AuthenticationPrincipal AuthPrincipal principal) {
        PageResult<InterviewSessionSummaryResponse> result = sessionService.list(
                principal.id(), status, directionId, page, pageSize);
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "恢复 / 查看面试")
    @GetMapping("/interview-sessions/{id}")
    public ApiResponse<InterviewSessionView> detail(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(sessionService.get(principal.id(), id));
    }

    @Operation(summary = "提交主问题作答")
    @PostMapping("/interview-sessions/{id}/answers")
    public ApiResponse<InterviewAnswerSubmitResponse> submitAnswer(
            @PathVariable("id") Long id,
            @RequestBody SubmitInterviewAnswerRequest request,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(sessionService.submitAnswer(principal.id(), id, request));
    }

    @Operation(summary = "提交追问问答")
    @PostMapping("/interview-sessions/{id}/answers/{question_id}/follow-up")
    public ApiResponse<InterviewNextResponse> submitFollowUp(
            @PathVariable("id") Long id,
            @PathVariable("question_id") Long questionId,
            @RequestBody FollowUpAnswerRequest request,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(sessionService.submitFollowUp(
                principal.id(), id, questionId, request));
    }

    @Operation(summary = "交卷")
    @PostMapping("/interview-sessions/{id}/submit")
    public ResponseEntity<ApiResponse<InterviewSubmitResponse>> submit(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal AuthPrincipal principal) {
        InterviewSubmitResponse response = sessionService.submit(principal.id(), id);
        if ("generating".equals(response.status())) {
            reportGenerator.generate(id);
        }
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok(response));
    }

    @Operation(summary = "报告状态 / 报告")
    @GetMapping("/interview-sessions/{id}/report")
    public ApiResponse<InterviewReportStatusResponse> report(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(sessionService.report(principal.id(), id));
    }

    @Operation(summary = "结束并删除面试")
    @PostMapping("/interview-sessions/{id}/abandon")
    public ResponseEntity<Void> abandon(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal AuthPrincipal principal) {
        sessionService.abandon(principal.id(), id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "获取报告 PDF")
    @GetMapping("/interview-sessions/{id}/report/pdf")
    public ApiResponse<InterviewReportPdfResponse> reportPdf(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(reportPdfService.download(principal.id(), id));
    }

    @Operation(summary = "重试报告生成")
    @PostMapping("/interview-sessions/{id}/report/retry")
    public ResponseEntity<ApiResponse<InterviewSubmitResponse>> retryReport(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal AuthPrincipal principal) {
        InterviewSubmitResponse response = sessionService.retryReport(principal.id(), id);
        reportGenerator.generate(id);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok(response));
    }
}