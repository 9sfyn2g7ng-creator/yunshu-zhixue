package com.yunshu.zhixue.modules.question.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.identity.service.AuditLogService;
import com.yunshu.zhixue.modules.question.dto.QuestionQuery;
import com.yunshu.zhixue.modules.question.dto.QuestionRequest;
import com.yunshu.zhixue.modules.question.dto.QuestionResponse;
import com.yunshu.zhixue.modules.question.dto.ReviewRequest;
import com.yunshu.zhixue.modules.question.dto.StatusResponse;
import com.yunshu.zhixue.modules.question.entity.Question;
import com.yunshu.zhixue.modules.question.mapper.QuestionBankOptionsMapper;
import com.yunshu.zhixue.modules.question.mapper.QuestionMapper;
import com.yunshu.zhixue.modules.question.mapper.row.CourseOptionRow;
import com.yunshu.zhixue.modules.question.service.QuestionFieldValidator.NormalizedPractice;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 刷题题库：列表 / 详情 / 新建 / 编辑 / 提交审核 / 审核 / 下架。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PracticeQuestionService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> STATUSES = Set.of("draft", "pending", "approved", "online", "offline");

    private final QuestionMapper questionMapper;
    private final QuestionBankOptionsMapper optionsMapper;
    private final QuestionFieldValidator validator;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public PageResult<QuestionResponse> list(QuestionQuery query) {
        PageWindow window = PageWindow.of(query.page(), query.pageSize());
        String status = normalizeStatus(query.status());
        String type = StringUtils.hasText(query.type()) && !"all".equals(query.type())
                ? validator.normalizeType(query.type())
                : null;
        String keyword = StringUtils.hasText(query.keyword()) ? query.keyword().trim() : null;

        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Question::getStatus, status);
        }
        if (type != null) {
            wrapper.eq(Question::getType, type);
        }
        if (query.courseId() != null) {
            wrapper.eq(Question::getCourseId, query.courseId());
        }
        if (keyword != null) {
            String likePattern = "%" + keyword + "%";
            wrapper.and(w -> w.like(Question::getStem, keyword)
                    .or().apply("""
                            EXISTS (
                              SELECT 1 FROM course c
                              JOIN learning_stage ls ON ls.id = c.stage_id
                              JOIN learning_direction ld ON ld.id = ls.direction_id
                              WHERE c.id = question.course_id
                                AND (c.name LIKE {0} OR ld.name LIKE {0})
                            )
                            """, likePattern));
        }
        wrapper.orderByDesc(Question::getUpdatedAt).orderByDesc(Question::getId);

        Page<Question> result = questionMapper.selectPage(
                new Page<>(window.page(), window.pageSize()), wrapper);
        Map<Long, CourseOptionRow> courses = toCourseMap(optionsMapper.selectCourses());
        List<QuestionResponse> items = result.getRecords().stream()
                .map(question -> toResponse(question, courses.get(question.getCourseId())))
                .toList();
        return PageResult.of(items, result.getTotal(), window.page(), window.pageSize());
    }

    public QuestionResponse detail(Long id) {
        Question question = requireQuestion(id);
        return toResponse(question, optionsMapper.selectCourseById(question.getCourseId()));
    }

    @Transactional
    public QuestionResponse create(QuestionRequest request, AuthPrincipal principal,
                                   HttpServletRequest httpRequest) {
        CourseOptionRow course = requireCourse(request.courseId());
        NormalizedPractice normalized = validator.validatePractice(request.type(), request.stem(),
                request.options(), request.answer(), request.explanation(), request.difficulty(),
                request.scorePoints());

        Question question = new Question();
        applyNormalized(question, course.getId(), normalized);
        question.setStatus("draft");
        question.setCreatedBy(principal.id());
        question.setUpdatedBy(principal.id());
        questionMapper.insert(question);

        Question saved = questionMapper.selectById(question.getId());
        audit(principal, "create", saved.getId(),
                Map.of("type", saved.getType(), "status", saved.getStatus()), httpRequest);
        return toResponse(saved, course);
    }

    @Transactional
    public QuestionResponse update(Long id, QuestionRequest request, AuthPrincipal principal,
                                   HttpServletRequest httpRequest) {
        Question target = requireQuestion(id);
        assertUpdatedAt(target, request.updatedAt());
        CourseOptionRow course = requireCourse(request.courseId());
        NormalizedPractice normalized = validator.validatePractice(request.type(), request.stem(),
                request.options(), request.answer(), request.explanation(), request.difficulty(),
                request.scorePoints());

        String nextStatus = Set.of("pending", "approved", "online").contains(target.getStatus())
                ? "draft" : target.getStatus();
        LambdaUpdateWrapper<Question> update = new LambdaUpdateWrapper<>();
        update.eq(Question::getId, id)
                .eq(Question::getUpdatedAt, target.getUpdatedAt())
                .set(Question::getCourseId, course.getId())
                .set(Question::getType, normalized.type())
                .set(Question::getStem, normalized.stem())
                .set(Question::getOptionsJson, normalized.optionsJson())
                .set(Question::getAnswerJson, normalized.answerJson())
                .set(Question::getExplanation, normalized.explanation())
                .set(Question::getDifficulty, normalized.difficulty())
                .set(Question::getScorePointsJson, normalized.scorePointsJson())
                .set(Question::getRejectReason, null)
                .set(Question::getUpdatedBy, principal.id());
        if (!nextStatus.equals(target.getStatus())) {
            update.set(Question::getStatus, nextStatus);
        }
        if (questionMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "数据已被修改，请刷新后重试");
        }

        Question saved = questionMapper.selectById(id);
        audit(principal, "update", id,
                Map.of("status", saved.getStatus(), "type", saved.getType()), httpRequest);
        return toResponse(saved, course);
    }

    @Transactional
    public StatusResponse submitReview(Long id, AuthPrincipal principal, HttpServletRequest httpRequest) {
        Question target = requireQuestion(id);
        if (!"draft".equals(target.getStatus()) && !"offline".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT,
                    "只有草稿或已下架题目可以提交审核");
        }
        LambdaUpdateWrapper<Question> update = new LambdaUpdateWrapper<>();
        update.eq(Question::getId, id)
                .eq(Question::getStatus, target.getStatus())
                .set(Question::getStatus, "pending")
                .set(Question::getRejectReason, null)
                .set(Question::getUpdatedBy, principal.id());
        if (questionMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "题目状态已变化，请刷新后重试");
        }
        audit(principal, "submit_review", id, Map.of("status", "pending"), httpRequest);
        return new StatusResponse("pending");
    }

    @Transactional
    public StatusResponse review(Long id, ReviewRequest request, AuthPrincipal principal,
                                 HttpServletRequest httpRequest) {
        Question target = requireQuestion(id);
        if (!"pending".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "只有待审核题目可以审核");
        }
        String decision = normalizeDecision(request.decision());
        String nextStatus = "approve".equals(decision) ? "approved" : "draft";
        String reason = null;
        if ("reject".equals(decision)) {
            if (!StringUtils.hasText(request.reason())) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "驳回时必须填写原因");
            }
            reason = request.reason().trim();
            if (reason.length() > 500) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "驳回原因不能超过 500 字符");
            }
        }

        LambdaUpdateWrapper<Question> update = new LambdaUpdateWrapper<>();
        update.eq(Question::getId, id)
                .eq(Question::getStatus, "pending")
                .set(Question::getStatus, nextStatus)
                .set(Question::getReviewedBy, principal.id())
                .set(Question::getReviewedAt, java.time.LocalDateTime.now(TimeUtil.SHANGHAI))
                .set(Question::getRejectReason, reason)
                .set(Question::getUpdatedBy, principal.id());
        if (questionMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "题目状态已变化，请刷新后重试");
        }
        audit(principal, "review", id, Map.of("decision", decision, "status", nextStatus), httpRequest);
        return new StatusResponse(nextStatus);
    }

    @Transactional
    public StatusResponse publish(Long id, AuthPrincipal principal, HttpServletRequest httpRequest) {
        Question target = requireQuestion(id);
        if (!"approved".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT,
                    "只有审核通过、待上架的题目可以上架");
        }
        LambdaUpdateWrapper<Question> update = new LambdaUpdateWrapper<>();
        update.eq(Question::getId, id)
                .eq(Question::getStatus, "approved")
                .set(Question::getStatus, "online")
                .set(Question::getUpdatedBy, principal.id());
        if (questionMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "题目状态已变化，请刷新后重试");
        }
        audit(principal, "publish", id, Map.of("status", "online"), httpRequest);
        return new StatusResponse("online");
    }

    @Transactional
    public StatusResponse offline(Long id, AuthPrincipal principal, HttpServletRequest httpRequest) {
        Question target = requireQuestion(id);
        if (!"online".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "只有已上架题目可以下架");
        }
        LambdaUpdateWrapper<Question> update = new LambdaUpdateWrapper<>();
        update.eq(Question::getId, id)
                .eq(Question::getStatus, "online")
                .set(Question::getStatus, "offline")
                .set(Question::getUpdatedBy, principal.id());
        if (questionMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "题目状态已变化，请刷新后重试");
        }
        questionMapper.deleteWrongQuestions(id);
        audit(principal, "offline", id, Map.of("status", "offline"), httpRequest);
        return new StatusResponse("offline");
    }

    private void applyNormalized(Question question, Long courseId, NormalizedPractice normalized) {
        question.setCourseId(courseId);
        question.setType(normalized.type());
        question.setStem(normalized.stem());
        question.setOptionsJson(normalized.optionsJson());
        question.setAnswerJson(normalized.answerJson());
        question.setExplanation(normalized.explanation());
        question.setDifficulty(normalized.difficulty());
        question.setScorePointsJson(normalized.scorePointsJson());
    }

    private QuestionResponse toResponse(Question question, CourseOptionRow course) {
        return new QuestionResponse(
                String.valueOf(question.getId()),
                course == null ? String.valueOf(question.getCourseId()) : String.valueOf(course.getId()),
                course == null ? null : course.getName(),
                course == null || course.getDirectionId() == null ? null : String.valueOf(course.getDirectionId()),
                course == null ? null : course.getDirectionName(),
                course == null || course.getStageId() == null ? null : String.valueOf(course.getStageId()),
                course == null ? null : course.getStageName(),
                question.getType(),
                question.getStem(),
                readJson(question.getOptionsJson()),
                readJson(question.getAnswerJson()),
                question.getExplanation(),
                question.getDifficulty(),
                readJson(question.getScorePointsJson()),
                question.getStatus(),
                toId(question.getCreatedBy()),
                toId(question.getUpdatedBy()),
                toId(question.getReviewedBy()),
                TimeUtil.toOffset(question.getReviewedAt()),
                question.getRejectReason(),
                TimeUtil.toOffset(question.getCreatedAt()),
                TimeUtil.toOffset(question.getUpdatedAt()));
    }

    private Question requireQuestion(Long id) {
        Question question = questionMapper.selectById(id);
        if (question == null) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "题目不存在");
        }
        return question;
    }

    private CourseOptionRow requireCourse(Long courseId) {
        if (courseId == null) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "请选择所属课程");
        }
        CourseOptionRow course = optionsMapper.selectCourseById(courseId);
        if (course == null) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "所属课程不存在");
        }
        return course;
    }

    private String normalizeStatus(String status) {
        if (!StringUtils.hasText(status) || "all".equals(status)) {
            return null;
        }
        if (!STATUSES.contains(status)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "题目状态不合法");
        }
        return status;
    }

    private String normalizeDecision(String decision) {
        if ("approve".equals(decision) || "reject".equals(decision)) {
            return decision;
        }
        throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "审核结果不合法");
    }

    private void assertUpdatedAt(Question target, OffsetDateTime requested) {
        if (target.getUpdatedAt() == null || requested == null) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "缺少更新时间，请刷新后重试");
        }
        Instant actual = target.getUpdatedAt().atZone(TimeUtil.SHANGHAI).toInstant()
                .truncatedTo(ChronoUnit.MILLIS);
        Instant expected = requested.toInstant().truncatedTo(ChronoUnit.MILLIS);
        if (!actual.equals(expected)) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "数据已被修改，请刷新后重试");
        }
    }

    private JsonNode readJson(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("题目 JSON 解析失败", ex);
        }
    }

    private Map<Long, CourseOptionRow> toCourseMap(List<CourseOptionRow> courses) {
        Map<Long, CourseOptionRow> map = new java.util.HashMap<>();
        for (CourseOptionRow course : courses) {
            map.put(course.getId(), course);
        }
        return map;
    }

    private String toId(Long id) {
        return id == null ? null : String.valueOf(id);
    }

    private void audit(AuthPrincipal principal, String action, Long questionId,
                       Map<String, Object> detail, HttpServletRequest request) {
        String detailJson = null;
        try {
            detailJson = objectMapper.writeValueAsString(detail);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize question audit detail, action={}, questionId={}", action, questionId);
        }
        auditLogService.record(principal.id(), action, "question", String.valueOf(questionId),
                detailJson, request);
    }

    private record PageWindow(int page, int pageSize) {

        static PageWindow of(int page, int pageSize) {
            int normalizedPage = page <= 0 ? 1 : page;
            int normalizedSize = pageSize <= 0
                    ? DEFAULT_PAGE_SIZE
                    : Math.min(pageSize, MAX_PAGE_SIZE);
            return new PageWindow(normalizedPage, normalizedSize);
        }
    }
}