package com.yunshu.zhixue.modules.learning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.learning.dto.StudentCourseCard;
import com.yunshu.zhixue.modules.learning.entity.CourseFavorite;
import com.yunshu.zhixue.modules.learning.mapper.CourseFavoriteMapper;
import com.yunshu.zhixue.modules.learning.mapper.StudentHomeMapper;
import com.yunshu.zhixue.modules.learning.mapper.row.HomeCourseRow;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentFavoriteService {

    private static final int DEFAULT_PAGE_SIZE = 12;
    private static final int MAX_PAGE_SIZE = 50;

    private final CourseFavoriteMapper favoriteMapper;
    private final StudentHomeMapper homeMapper;
    private final StudentCourseCardAssembler cardAssembler;

    @Transactional
    public void add(Long studentId, Long courseId) {
        requireOnlineCourse(studentId, courseId);
        CourseFavorite existing = find(studentId, courseId);
        if (existing != null) {
            return;
        }
        CourseFavorite favorite = new CourseFavorite();
        favorite.setStudentId(studentId);
        favorite.setCourseId(courseId);
        favorite.setCreatedAt(LocalDateTime.now(TimeUtil.SHANGHAI));
        try {
            favoriteMapper.insert(favorite);
        } catch (DuplicateKeyException ignored) {
            // 并发重复收藏时按幂等成功处理
        }
    }

    @Transactional
    public void remove(Long studentId, Long courseId) {
        favoriteMapper.delete(new LambdaQueryWrapper<CourseFavorite>()
                .eq(CourseFavorite::getStudentId, studentId)
                .eq(CourseFavorite::getCourseId, courseId));
    }

    public PageResult<StudentCourseCard> list(Long studentId, Long directionId, Long stageId,
                                              String keyword, Integer page, Integer pageSize) {
        int targetPage = page == null || page < 1 ? 1 : page;
        int targetSize = pageSize == null || pageSize < 1
                ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        String normalizedKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        long total = homeMapper.countFavorites(
                studentId, directionId, stageId, normalizedKeyword);
        List<StudentCourseCard> items = homeMapper.selectFavorites(
                        studentId, directionId, stageId, normalizedKeyword,
                        (long) (targetPage - 1) * targetSize, targetSize)
                .stream()
                .map(cardAssembler::toCard)
                .toList();
        return PageResult.of(items, total, targetPage, targetSize);
    }

    private CourseFavorite find(Long studentId, Long courseId) {
        return favoriteMapper.selectOne(new LambdaQueryWrapper<CourseFavorite>()
                .eq(CourseFavorite::getStudentId, studentId)
                .eq(CourseFavorite::getCourseId, courseId)
                .last("LIMIT 1"));
    }

    private void requireOnlineCourse(Long studentId, Long courseId) {
        HomeCourseRow course = homeMapper.selectCourse(studentId, courseId);
        if (course == null) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "课程不存在或已下架");
        }
    }
}