package com.yunshu.zhixue.modules.learning.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.learning.dto.CourseViewRequest;
import com.yunshu.zhixue.modules.learning.dto.HomeResponse;
import com.yunshu.zhixue.modules.learning.dto.LearningRecordUpdateRequest;
import com.yunshu.zhixue.modules.learning.dto.LearningRecordUpdateResponse;
import com.yunshu.zhixue.modules.learning.dto.StudentCourseCard;
import com.yunshu.zhixue.modules.learning.service.StudentHomeService;
import com.yunshu.zhixue.modules.learning.service.StudentLearningService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "学员首页与学习记录")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class StudentHomeController {

    private final StudentHomeService homeService;
    private final StudentLearningService learningService;

    @Operation(summary = "学员首页聚合")
    @GetMapping("/home")
    public ApiResponse<HomeResponse> home(@AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(homeService.home(principal.id()));
    }

    @Operation(summary = "标记学完 / 撤销学完")
    @PutMapping("/me/learning-records/{course_id}")
    public ApiResponse<LearningRecordUpdateResponse> updateLearningRecord(
            @PathVariable("course_id") Long courseId,
            @Valid @RequestBody LearningRecordUpdateRequest request,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(learningService.updateCompleted(
                principal.id(), courseId, request.completed()));
    }

    @Operation(summary = "我的学习历史")
    @GetMapping("/me/learning-records")
    public ApiResponse<List<StudentCourseCard>> learningRecords(
            @RequestParam(name = "direction_id", required = false) Long directionId,
            @RequestParam(name = "stage_id", required = false) Long stageId,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "page", defaultValue = "1") Integer page,
            @RequestParam(name = "page_size", defaultValue = "12") Integer pageSize,
            @AuthenticationPrincipal AuthPrincipal principal) {
        PageResult<StudentCourseCard> result = learningService.learningHistory(
                principal.id(), directionId, stageId, status, keyword, page, pageSize);
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "记录进入课程")
    @PostMapping("/me/course-views")
    public ResponseEntity<Void> recordCourseView(
            @Valid @RequestBody CourseViewRequest request,
            @AuthenticationPrincipal AuthPrincipal principal) {
        learningService.recordView(principal.id(), request.courseId(), request.page());
        return ResponseEntity.noContent().build();
    }
}