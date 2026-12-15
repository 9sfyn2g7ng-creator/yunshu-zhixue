package com.yunshu.zhixue.modules.practice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.practice.dto.WrongQuestionDetailResponse;
import com.yunshu.zhixue.modules.practice.dto.WrongQuestionGroupsResponse;
import com.yunshu.zhixue.modules.practice.mapper.WrongQuestionMapper;
import com.yunshu.zhixue.modules.practice.mapper.row.WrongQuestionDetailRow;
import com.yunshu.zhixue.modules.practice.mapper.row.WrongQuestionRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 错题本按课程聚合，只返回题干，不带答案与解析。
 */
@Service
@RequiredArgsConstructor
public class WrongBookService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private final WrongQuestionMapper wrongQuestionMapper;
    private final ObjectMapper objectMapper;

    public record WrongBookResult(
            WrongQuestionGroupsResponse groups,
            long total,
            int page,
            int pageSize
    ) {
    }

    public WrongBookResult list(Long studentId, Long courseId, Integer page, Integer pageSize) {
        int targetPage = page == null || page < 1 ? 1 : page;
        int targetSize = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE
                : Math.min(pageSize, MAX_PAGE_SIZE);

        long total = wrongQuestionMapper.countPage(studentId, courseId);
        List<WrongQuestionRow> rows = wrongQuestionMapper.selectPage(studentId, courseId,
                (long) (targetPage - 1) * targetSize, targetSize);

        Map<Long, GroupBuilder> groups = new LinkedHashMap<>();
        for (WrongQuestionRow row : rows) {
            GroupBuilder group = groups.computeIfAbsent(row.getCourseId(),
                    id -> new GroupBuilder(String.valueOf(id), row.getCourseName()));
            group.questions.add(new WrongQuestionGroupsResponse.WrongQuestionItem(
                    new WrongQuestionGroupsResponse.WrongQuestionPublic(
                            String.valueOf(row.getQuestionId()), row.getType(), row.getStem()),
                    TimeUtil.toOffset(row.getLastWrongAt())));
        }
        WrongQuestionGroupsResponse response = new WrongQuestionGroupsResponse(
                groups.values().stream().map(GroupBuilder::toResponse).toList());
        return new WrongBookResult(response, total, targetPage, targetSize);
    }

    /**
     * 错题解析：仅本人错题本中的题目可读；题目或课程下架后返回 404。
     */
    public WrongQuestionDetailResponse detail(Long studentId, Long questionId) {
        WrongQuestionDetailRow row = wrongQuestionMapper.selectDetail(studentId, questionId);
        if (row == null) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "错题不存在或已移除");
        }
        return new WrongQuestionDetailResponse(
                new WrongQuestionDetailResponse.WrongQuestionDetail(
                        String.valueOf(row.getQuestionId()),
                        String.valueOf(row.getCourseId()),
                        row.getCourseName(),
                        row.getType(),
                        row.getStem(),
                        readJson(row.getOptionsJson()),
                        row.getDifficulty(),
                        readJson(row.getAnswerJson()),
                        row.getExplanation(),
                        readJson(row.getScorePointsJson())),
                TimeUtil.toOffset(row.getLastWrongAt()));
    }

    private JsonNode readJson(String json) {
        if (!StringUtils.hasText(json)) {
            return objectMapper.getNodeFactory().nullNode();
        }
        try {
            JsonNode node = objectMapper.readTree(json);
            return node == null ? objectMapper.getNodeFactory().nullNode() : node;
        } catch (JsonProcessingException e) {
            return objectMapper.getNodeFactory().nullNode();
        }
    }

    private static final class GroupBuilder {
        private final String courseId;
        private final String courseName;
        private final List<WrongQuestionGroupsResponse.WrongQuestionItem> questions = new ArrayList<>();

        private GroupBuilder(String courseId, String courseName) {
            this.courseId = courseId;
            this.courseName = courseName;
        }

        private WrongQuestionGroupsResponse.WrongGroup toResponse() {
            return new WrongQuestionGroupsResponse.WrongGroup(courseId, courseName,
                    questions.size(), questions);
        }
    }
}