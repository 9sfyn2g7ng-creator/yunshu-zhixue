package com.yunshu.zhixue.modules.learning.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.learning.dto.StudyPlanResponse;
import com.yunshu.zhixue.modules.learning.dto.StudyPlanUpdateRequest;
import com.yunshu.zhixue.modules.learning.service.StudentStudyPlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "学员学习计划")
@RestController
@RequestMapping("/api/v1/me/study-plan")
@RequiredArgsConstructor
public class StudentStudyPlanController {

    private final StudentStudyPlanService studyPlanService;

    @Operation(summary = "我的周学习计划与进度")
    @GetMapping
    public ApiResponse<StudyPlanResponse> get(
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(studyPlanService.get(principal.id()));
    }

    @Operation(summary = "修改周学习目标")
    @PutMapping
    public ApiResponse<StudyPlanResponse> update(
            @Valid @RequestBody StudyPlanUpdateRequest request,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(studyPlanService.update(principal.id(), request));
    }
}