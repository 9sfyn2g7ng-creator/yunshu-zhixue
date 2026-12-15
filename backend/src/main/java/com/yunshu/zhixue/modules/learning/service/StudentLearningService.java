package com.yunshu.zhixue.modules.learning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.learning.dto.LearningProgressResponse;
import com.yunshu.zhixue.modules.learning.dto.LearningRecordUpdateResponse;
import com.yunshu.zhixue.modules.learning.dto.StudentCourseCard;
import com.yunshu.zhixue.modules.learning.entity.LearningRecord;
import com.yunshu.zhixue.modules.learning.mapper.LearningRecordMapper;
import com.yunshu.zhixue.modules.learning.mapper.StudentHomeMapper;
import com.yunshu.zhixue.modules.learning.mapper.row.HomeCourseRow;
import com.yunshu.zhixue.modules.learning.mapper.row.StageProgressRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class StudentLearningService {

    private static final int DEFAULT_PAGE_SIZE = 12;
    private static final int MAX_PAGE_SIZE = 50;
    private static final Set<String> HISTORY_STATUSES = Set.of("completed", "learning");

    private final LearningRecordMapper recordMapper;
    private final StudentHomeMapper homeMapper;
    private final StudentCourseCardAssembler cardAssembler;
    private final StudentStudyActivityService activityService;

    public PageResult<StudentCourseCard> learningHistory(Long studentId, Long directionId,
                                                         Long stageId, String status,
                                                         String keyword, Integer page,
                                                         Integer pageSize) {
        int targetPage = page == null || page < 1 ? 1 : page;
        int targetSize = pageSize == null || pageSize < 1
                ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        String normalizedStatus = normalizeHistoryStatus(status);
        String normalizedKeyword = normalizeKeyword(keyword);
        long total = homeMapper.countLearningHistory(
                studentId, directionId, stageId, normalizedStatus, normalizedKeyword);
        List<StudentCourseCard> items = homeMapper.selectLearningHistory(
                        studentId, directionId, stageId, normalizedStatus, normalizedKeyword,
                        (long) (targetPage - 1) * targetSize, targetSize)
                .stream()
                .map(cardAssembler::toCard)
                .toList();
        return PageResult.of(items, total, targetPage, targetSize);
    }

    @Transactional
    public LearningRecordUpdateResponse updateCompleted(Long studentId, Long courseId,
                                                        boolean completed) {
        requireOnlineCourse(studentId, courseId);
        LearningRecord record = findRecord(studentId, courseId);
        LocalDateTime now = LocalDateTime.now(TimeUtil.SHANGHAI);

        if (completed) {
            if (record == null) {
                record = new LearningRecord();
                record.setStudentId(studentId);
                record.setCourseId(courseId);
                record.setCompletedAt(now);
                recordMapper.insert(record);
            } else {
                recordMapper.update(null, new LambdaUpdateWrapper<LearningRecord>()
                        .eq(LearningRecord::getId, record.getId())
                        .set(LearningRecord::getCompletedAt, now));
                record.setCompletedAt(now);
            }
        } else if (record != null) {
            if (record.getLastViewedAt() == null) {
                recordMapper.deleteById(record.getId());
                record = null;
            } else {
                recordMapper.update(null, new LambdaUpdateWrapper<LearningRecord>()
                        .eq(LearningRecord::getId, record.getId())
                        .set(LearningRecord::getCompletedAt, null));
                record.setCompletedAt(null);
            }
        }

        if (completed) {
            activityService.recordToday(studentId);
        }
        StageProgressRow progress = homeMapper.selectStageProgress(studentId, courseId);
        return new LearningRecordUpdateResponse(
                String.valueOf(courseId),
                record == null ? null : TimeUtil.toOffset(record.getCompletedAt()),
                record == null ? null : TimeUtil.toOffset(record.getLastViewedAt()),
                toProgress(progress));
    }

    @Transactional
    public void recordView(Long studentId, Long courseId, Integer page) {
        HomeCourseRow course = requireOnlineCourse(studentId, courseId);
        Integer lastPage = resolveLastPage(course, page);
        LearningRecord record = findRecord(studentId, courseId);
        LocalDateTime now = LocalDateTime.now(TimeUtil.SHANGHAI);
        if (record == null) {
            LearningRecord created = new LearningRecord();
            created.setStudentId(studentId);
            created.setCourseId(courseId);
            created.setLastViewedAt(now);
            created.setLastPage(lastPage);
            recordMapper.insert(created);
        } else {
            LambdaUpdateWrapper<LearningRecord> update = new LambdaUpdateWrapper<LearningRecord>()
                    .eq(LearningRecord::getId, record.getId())
                    .set(LearningRecord::getLastViewedAt, now);
            // 未传页码时保留上一次记录的集数
            if (lastPage != null) {
                update.set(LearningRecord::getLastPage, lastPage);
            }
            recordMapper.update(null, update);
        }
        activityService.recordToday(studentId);
    }

    private Integer resolveLastPage(HomeCourseRow course, Integer page) {
        if (page == null) {
            return null;
        }
        int videoCount = course.getVideoCount() == null ? 0 : course.getVideoCount();
        if (videoCount > 0 && page > videoCount) {
            throw BusinessException.badRequest(
                    ErrorCode.VALIDATION_ERROR, "page 超出课程视频集数范围");
        }
        return page;
    }

    private HomeCourseRow requireOnlineCourse(Long studentId, Long courseId) {
        HomeCourseRow course = homeMapper.selectCourse(studentId, courseId);
        if (course == null) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "课程不存在或已下架");
        }
        return course;
    }

    private LearningRecord findRecord(Long studentId, Long courseId) {
        return recordMapper.selectOne(new LambdaQueryWrapper<LearningRecord>()
                .eq(LearningRecord::getStudentId, studentId)
                .eq(LearningRecord::getCourseId, courseId)
                .last("LIMIT 1"));
    }

    private String normalizeHistoryStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return null;
        }
        if (!HISTORY_STATUSES.contains(status)) {
            throw BusinessException.unprocessable(
                    ErrorCode.VALIDATION_ERROR, "学习状态不合法");
        }
        return status;
    }

    private String normalizeKeyword(String keyword) {
        return StringUtils.hasText(keyword) ? keyword.trim() : null;
    }

    private LearningProgressResponse toProgress(StageProgressRow row) {
        if (row == null) {
            return null;
        }
        int total = row.getTotalRequired() == null ? 0 : row.getTotalRequired().intValue();
        int completed = row.getCompletedRequired() == null
                ? 0 : row.getCompletedRequired().intValue();
        int pct = total <= 0 ? 0 : (int) Math.round(completed * 100.0 / total);
        return new LearningProgressResponse(
                String.valueOf(row.getStageId()), row.getStageName(),
                String.valueOf(row.getDirectionId()), row.getDirectionName(),
                total, completed, pct);
    }
}