package com.yunshu.zhixue.modules.learning.service;

import com.yunshu.zhixue.modules.learning.dto.HomeResponse;
import com.yunshu.zhixue.modules.learning.dto.HomeResponse.ContinueLearning;
import com.yunshu.zhixue.modules.learning.dto.HomeResponse.DirectionRef;
import com.yunshu.zhixue.modules.learning.dto.HomeResponse.HomeDirection;
import com.yunshu.zhixue.modules.learning.dto.HomeResponse.HomeSummary;
import com.yunshu.zhixue.modules.learning.dto.HomeResponse.StageRef;
import com.yunshu.zhixue.modules.learning.dto.StudentCourseCard;
import com.yunshu.zhixue.modules.learning.mapper.StudentHomeMapper;
import com.yunshu.zhixue.modules.learning.mapper.row.HomeCourseRow;
import com.yunshu.zhixue.modules.learning.mapper.row.HomeDirectionRow;
import com.yunshu.zhixue.modules.learning.mapper.row.HomeSummaryRow;
import com.yunshu.zhixue.modules.learning.mapper.row.LearningActivityRow;
import com.yunshu.zhixue.modules.learning.mapper.row.PracticeActivityRow;
import com.yunshu.zhixue.modules.learning.mapper.row.StageProgressRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentHomeService {

    private final StudentHomeMapper homeMapper;
    private final StudentCourseCardAssembler cardAssembler;

    public HomeResponse home(Long studentId) {
        HomeSummaryRow summaryRow = homeMapper.selectSummary(studentId);
        List<HomeDirection> directions = homeMapper.selectDirections(studentId).stream()
                .map(this::toDirection)
                .toList();
        List<StudentCourseCard> recommended = homeMapper.selectRecommendedCourses(studentId).stream()
                .map(cardAssembler::toCard)
                .toList();
        return new HomeResponse(
                resolveContinue(studentId),
                directions,
                recommended,
                new HomeSummary(
                        value(summaryRow == null ? null : summaryRow.getCompletedCourses()),
                        value(summaryRow == null ? null : summaryRow.getPracticeCount()),
                        value(summaryRow == null ? null : summaryRow.getWrongCount()),
                        value(summaryRow == null ? null : summaryRow.getInterviewCount())));
    }

    private ContinueLearning resolveContinue(Long studentId) {
        LearningActivityRow learning = homeMapper.selectLatestLearningActivity(studentId);
        PracticeActivityRow practice = homeMapper.selectLatestPracticeActivity(studentId);
        if (learning == null && practice == null) {
            return null;
        }

        Long candidateId = null;
        String reason = null;
        boolean learningLatest = learning != null
                && (practice == null || !learning.getActivityAt().isBefore(practice.getActivityAt()));
        if (learningLatest) {
            candidateId = learning.getCourseId();
            reason = "最近进入课程";
            if (learning.getCompletedAt() != null
                    && (learning.getLastViewedAt() == null
                    || !learning.getCompletedAt().isBefore(learning.getLastViewedAt()))) {
                reason = "最近标记学完";
            }
        } else if (practice.getCourseId() != null) {
            candidateId = practice.getCourseId();
            reason = "最近练习";
        } else if (practice.getStageId() != null) {
            candidateId = homeMapper.selectFirstIncompleteCourse(
                    studentId, practice.getStageId(), null);
            reason = "最近练习";
        }

        HomeCourseRow course = candidateId == null
                ? null : homeMapper.selectCourse(studentId, candidateId);
        if (course == null) {
            candidateId = homeMapper.selectFirstIncompleteCourse(studentId, null, null);
            course = candidateId == null ? null : homeMapper.selectCourse(studentId, candidateId);
            reason = "推荐继续";
        }
        if (course == null) {
            return null;
        }

        StageProgressRow progress = homeMapper.selectStageProgress(studentId, course.getId());
        if (progress == null) {
            return null;
        }
        if (Boolean.TRUE.equals(course.getIsCompleted())
                || value(progress.getCompletedRequired()) >= value(progress.getTotalRequired())) {
            Long nextId = homeMapper.selectFirstIncompleteCourse(
                    studentId, progress.getStageId(), null);
            if (nextId == null) {
                nextId = homeMapper.selectFirstIncompleteCourse(
                        studentId, null, progress.getDirectionId());
            }
            if (nextId == null) {
                nextId = homeMapper.selectFirstIncompleteCourse(studentId, null, null);
            }
            if (nextId == null) {
                return null;
            }
            course = homeMapper.selectCourse(studentId, nextId);
            if (course == null) {
                return null;
            }
            progress = homeMapper.selectStageProgress(studentId, nextId);
            if (progress == null) {
                return null;
            }
            reason = "继续下一门课";
        }

        int total = (int) value(progress.getTotalRequired());
        int completed = (int) value(progress.getCompletedRequired());
        return new ContinueLearning(
                cardAssembler.toCard(course),
                new StageRef(String.valueOf(progress.getStageId()), progress.getStageName()),
                new DirectionRef(String.valueOf(progress.getDirectionId()), progress.getDirectionName()),
                reason,
                completed,
                total,
                percent(completed, total));
    }

    private HomeDirection toDirection(HomeDirectionRow row) {
        int total = (int) value(row.getCourseCount());
        int completed = (int) value(row.getCompletedCourses());
        return new HomeDirection(
                String.valueOf(row.getId()),
                row.getName(),
                row.getDescription(),
                (int) value(row.getStageCount()),
                total,
                completed,
                percent(completed, total));
    }

    private int percent(int completed, int total) {
        return total <= 0 ? 0 : (int) Math.round(completed * 100.0 / total);
    }

    private long value(Long value) {
        return value == null ? 0 : value;
    }
}