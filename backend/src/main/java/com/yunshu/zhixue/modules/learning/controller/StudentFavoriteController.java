package com.yunshu.zhixue.modules.learning.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.learning.dto.StudentCourseCard;
import com.yunshu.zhixue.modules.learning.service.StudentFavoriteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "学员课程收藏")
@RestController
@RequestMapping("/api/v1/me/course-favorites")
@RequiredArgsConstructor
public class StudentFavoriteController {

    private final StudentFavoriteService favoriteService;

    @Operation(summary = "我的课程收藏")
    @GetMapping
    public ApiResponse<List<StudentCourseCard>> list(
            @RequestParam(name = "direction_id", required = false) Long directionId,
            @RequestParam(name = "stage_id", required = false) Long stageId,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "page", defaultValue = "1") Integer page,
            @RequestParam(name = "page_size", defaultValue = "12") Integer pageSize,
            @AuthenticationPrincipal AuthPrincipal principal) {
        PageResult<StudentCourseCard> result = favoriteService.list(
                principal.id(), directionId, stageId, keyword, page, pageSize);
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "收藏课程")
    @PostMapping("/{course_id}")
    public ResponseEntity<Void> add(
            @PathVariable("course_id") Long courseId,
            @AuthenticationPrincipal AuthPrincipal principal) {
        favoriteService.add(principal.id(), courseId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "取消收藏课程")
    @DeleteMapping("/{course_id}")
    public ResponseEntity<Void> remove(
            @PathVariable("course_id") Long courseId,
            @AuthenticationPrincipal AuthPrincipal principal) {
        favoriteService.remove(principal.id(), courseId);
        return ResponseEntity.noContent().build();
    }
}