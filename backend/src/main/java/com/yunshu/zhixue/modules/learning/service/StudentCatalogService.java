package com.yunshu.zhixue.modules.learning.service;

import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.modules.learning.dto.StudentCourseCard;
import com.yunshu.zhixue.modules.learning.dto.StudentDirectionDetailResponse;
import com.yunshu.zhixue.modules.learning.dto.StudentDirectionSummaryResponse;
import com.yunshu.zhixue.modules.learning.mapper.StudentCatalogMapper;
import com.yunshu.zhixue.modules.learning.mapper.StudentHomeMapper;
import com.yunshu.zhixue.modules.learning.mapper.row.DirectionCourseRow;
import com.yunshu.zhixue.modules.learning.mapper.row.HomeDirectionRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StudentCatalogService {

    private final StudentHomeMapper homeMapper;
    private final StudentCatalogMapper catalogMapper;
    private final StudentCourseCardAssembler cardAssembler;

    public List<StudentDirectionSummaryResponse> directions(Long studentId) {
        return homeMapper.selectDirections(studentId).stream()
                .map(this::toSummary)
                .toList();
    }

    public StudentDirectionDetailResponse directionDetail(Long studentId, Long directionId,
                                                          boolean includeProgress) {
        long queryStudentId = includeProgress ? studentId : 0L;
        HomeDirectionRow direction = homeMapper.selectDirections(queryStudentId).stream()
                .filter(row -> row.getId().equals(directionId))
                .findFirst()
                .orElseThrow(() -> BusinessException.notFound(
                        ErrorCode.NOT_FOUND, "方向不存在或已下架"));

        Map<Long, StageBuilder> stages = new LinkedHashMap<>();
        for (DirectionCourseRow row : catalogMapper.selectDirectionCourses(queryStudentId, directionId)) {
            StageBuilder stage = stages.computeIfAbsent(row.getStageId(), id -> new StageBuilder(
                    String.valueOf(row.getStageId()), row.getStageName(),
                    row.getStageDescription()));
            if (row.getCourseId() == null) {
                continue;
            }
            stage.courseCount++;
            boolean required = Boolean.TRUE.equals(row.getIsRequired());
            boolean completed = Boolean.TRUE.equals(row.getIsCompleted());
            if (required) {
                stage.requiredCourseCount++;
                if (completed) {
                    stage.completedRequired++;
                }
            }
            stage.courses.add(cardAssembler.toCard(row));
        }

        List<StudentDirectionDetailResponse.StageDetail> stageDetails = stages.values().stream()
                .map(StageBuilder::toResponse)
                .toList();
        return new StudentDirectionDetailResponse(
                new StudentDirectionDetailResponse.DirectionInfo(
                        String.valueOf(direction.getId()),
                        direction.getName(),
                        direction.getDescription(),
                        (int) value(direction.getStageCount()),
                        (int) value(direction.getCourseCount()),
                        (int) value(direction.getCompletedCourses()),
                        percent(value(direction.getCompletedCourses()), value(direction.getCourseCount()))),
                stageDetails);
    }

    private StudentDirectionSummaryResponse toSummary(HomeDirectionRow row) {
        return new StudentDirectionSummaryResponse(
                String.valueOf(row.getId()),
                row.getName(),
                row.getDescription(),
                (int) value(row.getStageCount()),
                (int) value(row.getCourseCount()),
                (int) value(row.getCompletedCourses()),
                percent(value(row.getCompletedCourses()), value(row.getCourseCount())));
    }

    private int percent(long completed, long total) {
        return total <= 0 ? 0 : (int) Math.round(completed * 100.0 / total);
    }

    private long value(Long value) {
        return value == null ? 0 : value;
    }

    private static final class StageBuilder {
        private final String id;
        private final String name;
        private final String description;
        private final List<StudentCourseCard> courses = new ArrayList<>();
        private int courseCount;
        private int requiredCourseCount;
        private int completedRequired;

        private StageBuilder(String id, String name, String description) {
            this.id = id;
            this.name = name;
            this.description = description;
        }

        private StudentDirectionDetailResponse.StageDetail toResponse() {
            int pct = requiredCourseCount <= 0
                    ? 0 : (int) Math.round(completedRequired * 100.0 / requiredCourseCount);
            return new StudentDirectionDetailResponse.StageDetail(
                    id, name, description, courseCount, requiredCourseCount,
                    completedRequired, pct, List.copyOf(courses));
        }
    }
}