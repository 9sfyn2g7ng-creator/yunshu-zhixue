package com.yunshu.zhixue.modules.learning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.learning.dto.CourseNoteDetailResponse;
import com.yunshu.zhixue.modules.learning.dto.CourseNoteResponse;
import com.yunshu.zhixue.modules.learning.dto.CourseNoteSaveRequest;
import com.yunshu.zhixue.modules.learning.entity.CourseNote;
import com.yunshu.zhixue.modules.learning.mapper.CourseNoteMapper;
import com.yunshu.zhixue.modules.learning.mapper.StudentHomeMapper;
import com.yunshu.zhixue.modules.learning.mapper.row.HomeCourseRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseNoteService {

    private static final int DEFAULT_PAGE_SIZE = 12;
    private static final int MAX_PAGE_SIZE = 50;

    private final CourseNoteMapper noteMapper;
    private final StudentHomeMapper homeMapper;
    private final StudentCourseCardAssembler cardAssembler;

    public PageResult<CourseNoteResponse> list(Long studentId, Long directionId, Long stageId,
                                               String keyword, Integer page, Integer pageSize) {
        int targetPage = page == null || page < 1 ? 1 : page;
        int targetSize = pageSize == null || pageSize < 1
                ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        String normalizedKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        long total = noteMapper.countNotes(
                studentId, directionId, stageId, normalizedKeyword);
        List<CourseNoteResponse> items = noteMapper.selectNotes(
                        studentId, directionId, stageId, normalizedKeyword,
                        (long) (targetPage - 1) * targetSize, targetSize)
                .stream()
                .map(this::toResponse)
                .toList();
        return PageResult.of(items, total, targetPage, targetSize);
    }

    public CourseNoteDetailResponse get(Long studentId, Long courseId) {
        CourseNote note = findNote(studentId, courseId);
        return note == null ? null : toDetail(note);
    }

    @Transactional
    public CourseNoteDetailResponse save(Long studentId, Long courseId,
                                         CourseNoteSaveRequest request) {
        HomeCourseRow course = requireOnlineCourse(studentId, courseId);
        validatePage(course, request.page());
        String content = request.content().trim();
        LocalDateTime now = LocalDateTime.now(TimeUtil.SHANGHAI);
        CourseNote note = findNote(studentId, courseId);
        if (note == null) {
            note = new CourseNote();
            note.setStudentId(studentId);
            note.setCourseId(courseId);
            note.setContent(content);
            note.setPage(request.page());
            note.setCreatedAt(now);
            note.setUpdatedAt(now);
            noteMapper.insert(note);
        } else {
            note.setContent(content);
            note.setPage(request.page());
            note.setUpdatedAt(now);
            noteMapper.updateById(note);
        }
        return toDetail(note);
    }

    @Transactional
    public void delete(Long studentId, Long courseId) {
        noteMapper.delete(new LambdaQueryWrapper<CourseNote>()
                .eq(CourseNote::getStudentId, studentId)
                .eq(CourseNote::getCourseId, courseId));
    }

    private CourseNoteResponse toResponse(HomeCourseRow row) {
        return new CourseNoteResponse(
                cardAssembler.toCard(row),
                row.getNoteContent(),
                row.getNotePage(),
                TimeUtil.toOffset(row.getNoteUpdatedAt()));
    }

    private CourseNoteDetailResponse toDetail(CourseNote note) {
        return new CourseNoteDetailResponse(
                note.getContent(),
                note.getPage(),
                TimeUtil.toOffset(note.getUpdatedAt()));
    }

    private CourseNote findNote(Long studentId, Long courseId) {
        return noteMapper.selectOne(new LambdaQueryWrapper<CourseNote>()
                .eq(CourseNote::getStudentId, studentId)
                .eq(CourseNote::getCourseId, courseId)
                .last("LIMIT 1"));
    }

    private HomeCourseRow requireOnlineCourse(Long studentId, Long courseId) {
        HomeCourseRow course = homeMapper.selectCourse(studentId, courseId);
        if (course == null) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "课程不存在或已下架");
        }
        return course;
    }

    private void validatePage(HomeCourseRow course, Integer page) {
        if (page == null) {
            return;
        }
        int videoCount = course.getVideoCount() == null ? 0 : course.getVideoCount();
        if (videoCount > 0 && page > videoCount) {
            throw BusinessException.badRequest(
                    ErrorCode.VALIDATION_ERROR, "page 超出课程视频集数范围");
        }
    }
}