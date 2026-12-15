package com.yunshu.zhixue.modules.learning.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.learning.dto.StudentCourseCard;
import com.yunshu.zhixue.modules.learning.mapper.row.DirectionCourseRow;
import com.yunshu.zhixue.modules.learning.mapper.row.HomeCourseRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 学员课程卡片统一组装：首页、方向详情、学习历史与收藏共用同一套字段口径。
 */
@Service
@RequiredArgsConstructor
public class StudentCourseCardAssembler {

    private final ObjectMapper objectMapper;

    public StudentCourseCard toCard(HomeCourseRow row) {
        return new StudentCourseCard(
                String.valueOf(row.getId()),
                row.getName(),
                row.getDescription(),
                coverImageUrl(row.getCoverFileId(), row.getCoverUrl()),
                row.getBilibiliUrl(),
                row.getBvid(),
                row.getDurationSeconds(),
                row.getVideoCount() == null ? 0 : row.getVideoCount(),
                row.getLastPage(),
                row.getUpName(),
                row.getDifficulty(),
                readTags(row.getTags()),
                Boolean.TRUE.equals(row.getIsRequired()),
                Boolean.TRUE.equals(row.getIsCompleted()),
                String.valueOf(row.getStageId()),
                row.getStageName(),
                String.valueOf(row.getDirectionId()),
                row.getDirectionName(),
                row.getFavoriteId() != null,
                TimeUtil.toOffset(row.getFavoritedAt()),
                TimeUtil.toOffset(row.getLastViewedAt()),
                TimeUtil.toOffset(row.getCompletedAt()));
    }

    public StudentCourseCard toCard(DirectionCourseRow row) {
        return new StudentCourseCard(
                String.valueOf(row.getCourseId()),
                row.getCourseName(),
                row.getCourseDescription(),
                coverImageUrl(row.getCoverFileId(), row.getCoverUrl()),
                row.getBilibiliUrl(),
                row.getBvid(),
                row.getDurationSeconds(),
                row.getVideoCount() == null ? 0 : row.getVideoCount(),
                row.getLastPage(),
                row.getUpName(),
                row.getDifficulty(),
                readTags(row.getTags()),
                Boolean.TRUE.equals(row.getIsRequired()),
                Boolean.TRUE.equals(row.getIsCompleted()),
                String.valueOf(row.getStageId()),
                row.getStageName(),
                String.valueOf(row.getDirectionId()),
                row.getDirectionName(),
                row.getFavoriteId() != null,
                TimeUtil.toOffset(row.getFavoritedAt()),
                TimeUtil.toOffset(row.getLastViewedAt()),
                TimeUtil.toOffset(row.getCompletedAt()));
    }

    private String coverImageUrl(Long coverFileId, String coverUrl) {
        return coverFileId == null ? coverUrl : "/api/v1/course-covers/" + coverFileId;
    }

    private JsonNode readTags(String tags) {
        if (!StringUtils.hasText(tags)) {
            return null;
        }
        try {
            return objectMapper.readTree(tags);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }
}