package com.yunshu.zhixue.modules.learning.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.learning.dto.CourseNoteDetailResponse;
import com.yunshu.zhixue.modules.learning.dto.CourseNoteResponse;
import com.yunshu.zhixue.modules.learning.dto.CourseNoteSaveRequest;
import com.yunshu.zhixue.modules.learning.service.CourseNoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "学员课程笔记")
@RestController
@RequestMapping("/api/v1/me/course-notes")
@RequiredArgsConstructor
public class StudentCourseNoteController {

    private final CourseNoteService noteService;

    @Operation(summary = "我的课程笔记")
    @GetMapping
    public ApiResponse<List<CourseNoteResponse>> list(
            @RequestParam(name = "direction_id", required = false) Long directionId,
            @RequestParam(name = "stage_id", required = false) Long stageId,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "page", defaultValue = "1") Integer page,
            @RequestParam(name = "page_size", defaultValue = "12") Integer pageSize,
            @AuthenticationPrincipal AuthPrincipal principal) {
        PageResult<CourseNoteResponse> result = noteService.list(
                principal.id(), directionId, stageId, keyword, page, pageSize);
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "查看某门课程的笔记")
    @GetMapping("/{course_id}")
    public ApiResponse<CourseNoteDetailResponse> get(
            @PathVariable("course_id") Long courseId,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(noteService.get(principal.id(), courseId));
    }

    @Operation(summary = "保存课程笔记")
    @PutMapping("/{course_id}")
    public ApiResponse<CourseNoteDetailResponse> save(
            @PathVariable("course_id") Long courseId,
            @Valid @RequestBody CourseNoteSaveRequest request,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(noteService.save(principal.id(), courseId, request));
    }

    @Operation(summary = "删除课程笔记")
    @DeleteMapping("/{course_id}")
    public ResponseEntity<Void> delete(
            @PathVariable("course_id") Long courseId,
            @AuthenticationPrincipal AuthPrincipal principal) {
        noteService.delete(principal.id(), courseId);
        return ResponseEntity.noContent().build();
    }
}