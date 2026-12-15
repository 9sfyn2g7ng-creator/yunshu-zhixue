package com.yunshu.zhixue.modules.practice.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.redis.RateLimiter;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.practice.dto.WrongQuestionAiDiagnosisRequest;
import com.yunshu.zhixue.modules.practice.dto.WrongQuestionAiDiagnosisResponse;
import com.yunshu.zhixue.modules.practice.dto.WrongQuestionAiExplainRequest;
import com.yunshu.zhixue.modules.practice.dto.WrongQuestionAiExplainResponse;
import com.yunshu.zhixue.modules.practice.dto.WrongQuestionDetailResponse;
import com.yunshu.zhixue.modules.practice.dto.WrongQuestionGroupsResponse;
import com.yunshu.zhixue.modules.practice.service.WrongBookAiService;
import com.yunshu.zhixue.modules.practice.service.WrongBookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Tag(name = "学员错题本")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class StudentWrongQuestionController {

    private static final int AI_LIMIT_PER_MINUTE = 10;

    private final WrongBookService wrongBookService;
    private final WrongBookAiService wrongBookAiService;
    private final RateLimiter rateLimiter;

    @Operation(summary = "错题列表（按课程分组）")
    @GetMapping("/wrong-questions")
    public ApiResponse<WrongQuestionGroupsResponse> list(
            @RequestParam(name = "course_id", required = false) Long courseId,
            @RequestParam(name = "page", defaultValue = "1") Integer page,
            @RequestParam(name = "page_size", defaultValue = "20") Integer pageSize,
            @AuthenticationPrincipal AuthPrincipal principal) {
        WrongBookService.WrongBookResult result = wrongBookService.list(
                principal.id(), courseId, page, pageSize);
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("page", result.page());
        meta.put("page_size", result.pageSize());
        meta.put("total", result.total());
        return ApiResponse.ok(result.groups(), meta);
    }

    @Operation(summary = "错题解析详情")
    @GetMapping("/wrong-questions/{question_id}")
    public ApiResponse<WrongQuestionDetailResponse> detail(
            @PathVariable("question_id") Long questionId,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(wrongBookService.detail(principal.id(), questionId));
    }

    @Operation(summary = "AI 错题讲解 / 追问")
    @PostMapping("/wrong-questions/{question_id}/ai-explain")
    public ApiResponse<WrongQuestionAiExplainResponse> aiExplain(
            @PathVariable("question_id") Long questionId,
            @RequestBody(required = false) WrongQuestionAiExplainRequest request,
            @AuthenticationPrincipal AuthPrincipal principal) {
        guardAiRate(principal.id());
        String question = request == null ? null : request.question();
        return ApiResponse.ok(wrongBookAiService.explain(principal.id(), questionId, question));
    }

    @Operation(summary = "AI 薄弱点诊断")
    @PostMapping("/wrong-questions/ai-diagnosis")
    public ApiResponse<WrongQuestionAiDiagnosisResponse> aiDiagnosis(
            @RequestBody(required = false) WrongQuestionAiDiagnosisRequest request,
            @AuthenticationPrincipal AuthPrincipal principal) {
        guardAiRate(principal.id());
        Long courseId = request == null ? null : request.courseId();
        Long stageId = request == null ? null : request.stageId();
        return ApiResponse.ok(wrongBookAiService.diagnose(principal.id(), courseId, stageId));
    }

    private void guardAiRate(Long studentId) {
        long count = rateLimiter.increment("wrong-ai:" + studentId, Duration.ofMinutes(1));
        if (count > AI_LIMIT_PER_MINUTE) {
            throw BusinessException.tooManyRequests(ErrorCode.RATE_LIMITED,
                    "AI 请求过于频繁，请稍后再试", 60);
        }
    }
}