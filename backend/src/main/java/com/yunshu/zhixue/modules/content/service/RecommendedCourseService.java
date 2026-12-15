package com.yunshu.zhixue.modules.content.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.content.dto.RecommendedCoursesResponse;
import com.yunshu.zhixue.modules.content.dto.RecommendedCoursesUpdateRequest;
import com.yunshu.zhixue.modules.content.entity.Course;
import com.yunshu.zhixue.modules.content.entity.RecommendedCourse;
import com.yunshu.zhixue.modules.content.mapper.ContentQueryMapper;
import com.yunshu.zhixue.modules.content.mapper.CourseMapper;
import com.yunshu.zhixue.modules.content.mapper.RecommendedCourseMapper;
import com.yunshu.zhixue.modules.identity.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendedCourseService {

    private static final int MAX_RECOMMENDED = 20;

    private final RecommendedCourseMapper recommendedCourseMapper;
    private final CourseMapper courseMapper;
    private final ContentQueryMapper queryMapper;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public RecommendedCoursesResponse get() {
        return new RecommendedCoursesResponse(queryMapper.selectRecommendedCourseIds().stream()
                .map(String::valueOf).toList());
    }

    @Transactional
    public RecommendedCoursesResponse update(RecommendedCoursesUpdateRequest request,
                                             AuthPrincipal principal,
                                             HttpServletRequest httpRequest) {
        List<Long> ids = request.courseIds() == null
                ? List.of()
                : new ArrayList<>(new LinkedHashSet<>(request.courseIds()));
        if (ids.size() > MAX_RECOMMENDED) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "首页推荐课程最多 20 门");
        }
        if (!ids.isEmpty()) {
            Long count = courseMapper.selectCount(new LambdaQueryWrapper<Course>()
                    .in(Course::getId, ids)
                    .eq(Course::getStatus, "online"));
            if (count == null || count != ids.size()) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                        "只能推荐已上架的课程");
            }
        }

        recommendedCourseMapper.delete(new LambdaQueryWrapper<>());
        for (int i = 0; i < ids.size(); i++) {
            RecommendedCourse recommended = new RecommendedCourse();
            recommended.setCourseId(ids.get(i));
            recommended.setSortOrder(i);
            recommended.setCreatedBy(principal.id());
            recommendedCourseMapper.insert(recommended);
        }
        audit(principal, ids.size(), httpRequest);
        return new RecommendedCoursesResponse(ids.stream().map(String::valueOf).toList());
    }

    private void audit(AuthPrincipal principal, int count, HttpServletRequest request) {
        String detail = null;
        try {
            detail = objectMapper.writeValueAsString(Map.of("course_count", count));
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize recommended course audit detail");
        }
        auditLogService.record(principal.id(), "update", "recommended_course", null,
                detail, request);
    }
}