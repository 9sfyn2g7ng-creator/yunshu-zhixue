package com.yunshu.zhixue.modules.practice.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.redis.RateLimiter;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.practice.dto.CreatePracticeSessionRequest;
import com.yunshu.zhixue.modules.practice.dto.PracticeResultResponse;
import com.yunshu.zhixue.modules.practice.dto.PracticeSessionCreateResponse;
import com.yunshu.zhixue.modules.practice.dto.PracticeSessionSummaryResponse;
import com.yunshu.zhixue.modules.practice.dto.PracticeSessionView;
import com.yunshu.zhixue.modules.practice.dto.PracticeSubmitResponse;
import com.yunshu.zhixue.modules.practice.dto.PracticeTimerResponse;
import com.yunshu.zhixue.modules.practice.dto.SaveAnswerRequest;
import com.yunshu.zhixue.modules.practice.dto.SaveAnswerResponse;
import com.yunshu.zhixue.modules.practice.dto.SavePracticeAnswersRequest;
import com.yunshu.zhixue.modules.practice.dto.SavePracticeAnswersResponse;
import com.yunshu.zhixue.modules.practice.service.PracticeAssemblyService;
import com.yunshu.zhixue.modules.practice.service.PracticeSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

@Tag(name = "学员练习与模考")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class StudentPracticeController {

    private static final int CREATE_LIMIT_PER_MINUTE = 30;
    private static final int SUBMIT_LIMIT_PER_MINUTE = 30;

    private final PracticeAssemblyService assemblyService;
    private final PracticeSessionService sessionService;
    private final RateLimiter rateLimiter;

    @Operation(summary = "创建练习 / 模考 / 错题重练")
    @PostMapping("/practice-sessions")
    public ResponseEntity<ApiResponse<PracticeSessionCreateResponse>> create(
            @RequestBody CreatePracticeSessionRequest request,
            @AuthenticationPrincipal AuthPrincipal principal) {
        guardRate(principal.id(), "create", CREATE_LIMIT_PER_MINUTE);
        PracticeAssemblyService.AssembleResult result = assemblyService.create(principal.id(), request);
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(ApiResponse.ok(result.response()));
    }

    @Operation(summary = "我的练习历史 / 未完成轮次")
    @GetMapping("/practice-sessions")
    public ApiResponse<List<PracticeSessionSummaryResponse>> list(
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "mode", required = false) String mode,
            @RequestParam(name = "direction_id", required = false) Long directionId,
            @RequestParam(name = "stage_id", required = false) Long stageId,
            @RequestParam(name = "course_id", required = false) Long courseId,
            @RequestParam(name = "question_count", required = false) Integer questionCount,
            @RequestParam(name = "start_date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "end_date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "page", defaultValue = "1") Integer page,
            @RequestParam(name = "page_size", defaultValue = "10") Integer pageSize,
            @AuthenticationPrincipal AuthPrincipal principal) {
        PageResult<PracticeSessionSummaryResponse> result = sessionService.list(
                principal.id(), status, mode, directionId, stageId, courseId, questionCount,
                startDate, endDate, sort, page, pageSize);
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "恢复 / 查看练习会话")
    @GetMapping("/practice-sessions/{id}")
    public ApiResponse<PracticeSessionView> detail(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(sessionService.get(principal.id(), id));
    }

    @Operation(summary = "保存作答 / 当前题号")
    @PatchMapping("/practice-sessions/{id}/answers/{question_id}")
    public ApiResponse<SaveAnswerResponse> saveAnswer(
            @PathVariable("id") Long id,
            @PathVariable("question_id") Long questionId,
            @RequestBody SaveAnswerRequest request,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(sessionService.saveAnswer(principal.id(), id, questionId, request));
    }

    @Operation(summary = "手动保存本轮全部作答")
    @PatchMapping("/practice-sessions/{id}/answers")
    public ApiResponse<SavePracticeAnswersResponse> saveAnswers(
            @PathVariable("id") Long id,
            @RequestBody SavePracticeAnswersRequest request,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(sessionService.saveAnswers(principal.id(), id, request));
    }

    @Operation(summary = "退出时丢弃无作答的空会话")
    @PostMapping("/practice-sessions/{id}/discard-if-empty")
    public ResponseEntity<Void> discardIfEmpty(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal AuthPrincipal principal) {
        sessionService.discardIfEmpty(principal.id(), id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "开始 / 恢复计时")
    @PostMapping("/practice-sessions/{id}/timer/resume")
    public ApiResponse<PracticeTimerResponse> resumeTimer(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(sessionService.resumeTimer(principal.id(), id));
    }

    @Operation(summary = "暂停计时")
    @PostMapping("/practice-sessions/{id}/timer/pause")
    public ApiResponse<PracticeTimerResponse> pauseTimer(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(sessionService.pauseTimer(principal.id(), id));
    }

    @Operation(summary = "提交整卷 / 交卷")
    @PostMapping("/practice-sessions/{id}/submit")
    public ApiResponse<PracticeSubmitResponse> submit(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal AuthPrincipal principal) {
        guardRate(principal.id(), "submit", SUBMIT_LIMIT_PER_MINUTE);
        return ApiResponse.ok(sessionService.submit(principal.id(), id));
    }

    @Operation(summary = "练习结果 / 判分状态")
    @GetMapping("/practice-sessions/{id}/result")
    public ApiResponse<PracticeResultResponse> result(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(sessionService.result(principal.id(), id));
    }

    @Operation(summary = "重试简答判分")
    @PostMapping("/practice-sessions/{id}/grading/retry")
    public ResponseEntity<ApiResponse<PracticeSubmitResponse>> retryGrading(
            @PathVariable("id") Long id,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.ok(sessionService.retryGrading(principal.id(), id)));
    }

    private void guardRate(Long studentId, String action, int limitPerMinute) {
        long count = rateLimiter.increment("practice:" + action + ":" + studentId, Duration.ofMinutes(1));
        if (count > limitPerMinute) {
            throw BusinessException.tooManyRequests(ErrorCode.PRACTICE_RATE_LIMITED,
                    "操作过于频繁，请稍后再试", 60);
        }
    }
}