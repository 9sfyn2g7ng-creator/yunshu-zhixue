package com.yunshu.zhixue.modules.question.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.modules.question.dto.QuestionBankOptionsResponse;
import com.yunshu.zhixue.modules.question.service.QuestionBankOptionsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台题库选项")
@RestController
@RequestMapping("/api/v1/admin/question-bank")
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN_SUPER_ADMIN', 'ROLE_ADMIN_CONTENT_OPERATOR')")
public class AdminQuestionBankOptionsController {

    private final QuestionBankOptionsService optionsService;

    @Operation(summary = "题库表单的方向 / 课程选项")
    @GetMapping("/options")
    public ApiResponse<QuestionBankOptionsResponse> options() {
        return ApiResponse.ok(optionsService.options());
    }
}