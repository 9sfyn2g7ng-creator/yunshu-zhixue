package com.yunshu.zhixue.modules.question.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.identity.service.AuditLogService;
import com.yunshu.zhixue.modules.question.dto.InterviewQuestionQuery;
import com.yunshu.zhixue.modules.question.dto.InterviewQuestionRequest;
import com.yunshu.zhixue.modules.question.dto.InterviewQuestionResponse;
import com.yunshu.zhixue.modules.question.dto.ReviewRequest;
import com.yunshu.zhixue.modules.question.dto.StatusResponse;
import com.yunshu.zhixue.modules.question.entity.InterviewQuestion;
import com.yunshu.zhixue.modules.question.mapper.InterviewQuestionMapper;
import com.yunshu.zhixue.modules.question.mapper.QuestionBankOptionsMapper;
import com.yunshu.zhixue.modules.question.mapper.row.DirectionOptionRow;
import com.yunshu.zhixue.modules.question.service.QuestionFieldValidator.NormalizedInterview;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 面试题库：列表 / 详情 / 新建 / 编辑 / 提交审核 / 审核 / 下架。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewQuestionService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> STATUSES = Set.of("draft", "pending", "approved", "online", "offline");

    private final InterviewQuestionMapper interviewQuestionMapper;
    private final QuestionBankOptionsMapper optionsMapper;
    private final QuestionFieldValidator validator;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public PageResult<InterviewQuestionResponse> list(InterviewQuestionQuery query) {
        PageWindow window = PageWindow.of(query.page(), query.pageSize());
        String status = normalizeStatus(query.status());
        String difficulty = StringUtils.hasText(query.difficulty()) && !"all".equals(query.difficulty())
                ? validator.normalizeDifficulty(query.difficulty())
                : null;
        String keyword = StringUtils.hasText(query.keyword()) ? query.keyword().trim() : null;

        LambdaQueryWrapper<InterviewQuestion> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(InterviewQuestion::getStatus, status);
        }
        if (difficulty != null) {
            wrapper.eq(InterviewQuestion::getDifficulty, difficulty);
        }
        if (query.directionId() != null) {
            wrapper.eq(InterviewQuestion::getDirectionId, query.directionId());
        }
        if (keyword != null) {
            String likePattern = "%" + keyword + "%";
            wrapper.and(w -> w.like(InterviewQuestion::getQuestionText, keyword)
                    .or().like(InterviewQuestion::getPosition, keyword)
                    .or().apply("""
                            EXISTS (
                              SELECT 1 FROM learning_direction ld
                              WHERE ld.id = interview_question.direction_id AND ld.name LIKE {0}
                            )
                            """, likePattern));
        }
        wrapper.orderByDesc(InterviewQuestion::getUpdatedAt).orderByDesc(InterviewQuestion::getId);

        Page<InterviewQuestion> result = interviewQuestionMapper.selectPage(
                new Page<>(window.page(), window.pageSize()), wrapper);
        Map<Long, DirectionOptionRow> directions = toDirectionMap(optionsMapper.selectDirections());
        List<InterviewQuestionResponse> items = result.getRecords().stream()
                .map(question -> toResponse(question, directions.get(question.getDirectionId())))
                .toList();
        return PageResult.of(items, result.getTotal(), window.page(), window.pageSize());
    }

    public InterviewQuestionResponse detail(Long id) {
        InterviewQuestion question = requireQuestion(id);
        return toResponse(question, optionsMapper.selectDirectionById(question.getDirectionId()));
    }

    @Transactional
    public InterviewQuestionResponse create(InterviewQuestionRequest request, AuthPrincipal principal,
                                            HttpServletRequest httpRequest) {
        DirectionOptionRow direction = requireDirection(request.directionId());
        NormalizedInterview normalized = validator.validateInterview(request.position(),
                request.difficulty(), request.round(), request.questionText(),
                request.referenceAnswer(), request.followUpHint());

        InterviewQuestion question = new InterviewQuestion();
        applyNormalized(question, direction.getId(), normalized);
        question.setStatus("draft");
        question.setCreatedBy(principal.id());
        question.setUpdatedBy(principal.id());
        interviewQuestionMapper.insert(question);

        InterviewQuestion saved = interviewQuestionMapper.selectById(question.getId());
        audit(principal, "create", saved.getId(),
                Map.of("difficulty", saved.getDifficulty(), "status", saved.getStatus()), httpRequest);
        return toResponse(saved, direction);
    }

    @Transactional
    public InterviewQuestionResponse update(Long id, InterviewQuestionRequest request,
                                            AuthPrincipal principal, HttpServletRequest httpRequest) {
        InterviewQuestion target = requireQuestion(id);
        assertUpdatedAt(target, request.updatedAt());
        DirectionOptionRow direction = requireDirection(request.directionId());
        NormalizedInterview normalized = validator.validateInterview(request.position(),
                request.difficulty(), request.round(), request.questionText(),
                request.referenceAnswer(), request.followUpHint());

        String nextStatus = Set.of("pending", "approved", "online").contains(target.getStatus())
                ? "draft" : target.getStatus();
        LambdaUpdateWrapper<InterviewQuestion> update = new LambdaUpdateWrapper<>();
        update.eq(InterviewQuestion::getId, id)
                .eq(InterviewQuestion::getUpdatedAt, target.getUpdatedAt())
                .set(InterviewQuestion::getDirectionId, direction.getId())
                .set(InterviewQuestion::getPosition, normalized.position())
                .set(InterviewQuestion::getDifficulty, normalized.difficulty())
                .set(InterviewQuestion::getRound, normalized.round())
                .set(InterviewQuestion::getQuestionText, normalized.questionText())
                .set(InterviewQuestion::getReferenceAnswer, normalized.referenceAnswer())
                .set(InterviewQuestion::getFollowUpHint, normalized.followUpHint())
                .set(InterviewQuestion::getRejectReason, null)
                .set(InterviewQuestion::getUpdatedBy, principal.id());
        if (!nextStatus.equals(target.getStatus())) {
            update.set(InterviewQuestion::getStatus, nextStatus);
        }
        if (interviewQuestionMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "数据已被修改，请刷新后重试");
        }

        InterviewQuestion saved = interviewQuestionMapper.selectById(id);
        audit(principal, "update", id,
                Map.of("status", saved.getStatus(), "difficulty", saved.getDifficulty()), httpRequest);
        return toResponse(saved, direction);
    }

    @Transactional
    public StatusResponse submitReview(Long id, AuthPrincipal principal, HttpServletRequest httpRequest) {
        InterviewQuestion target = requireQuestion(id);
        if (!"draft".equals(target.getStatus()) && !"offline".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT,
                    "只有草稿或已下架题目可以提交审核");
        }
        LambdaUpdateWrapper<InterviewQuestion> update = new LambdaUpdateWrapper<>();
        update.eq(InterviewQuestion::getId, id)
                .eq(InterviewQuestion::getStatus, target.getStatus())
                .set(InterviewQuestion::getStatus, "pending")
                .set(InterviewQuestion::getRejectReason, null)
                .set(InterviewQuestion::getUpdatedBy, principal.id());
        if (interviewQuestionMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "题目状态已变化，请刷新后重试");
        }
        audit(principal, "submit_review", id, Map.of("status", "pending"), httpRequest);
        return new StatusResponse("pending");
    }

    @Transactional
    public StatusResponse review(Long id, ReviewRequest request, AuthPrincipal principal,
                                 HttpServletRequest httpRequest) {
        InterviewQuestion target = requireQuestion(id);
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

        LambdaUpdateWrapper<InterviewQuestion> update = new LambdaUpdateWrapper<>();
        update.eq(InterviewQuestion::getId, id)
                .eq(InterviewQuestion::getStatus, "pending")
                .set(InterviewQuestion::getStatus, nextStatus)
                .set(InterviewQuestion::getReviewedBy, principal.id())
                .set(InterviewQuestion::getReviewedAt, LocalDateTime.now(TimeUtil.SHANGHAI))
                .set(InterviewQuestion::getRejectReason, reason)
                .set(InterviewQuestion::getUpdatedBy, principal.id());
        if (interviewQuestionMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "题目状态已变化，请刷新后重试");
        }
        audit(principal, "review", id, Map.of("decision", decision, "status", nextStatus), httpRequest);
        return new StatusResponse(nextStatus);
    }

    @Transactional
    public StatusResponse publish(Long id, AuthPrincipal principal, HttpServletRequest httpRequest) {
        InterviewQuestion target = requireQuestion(id);
        if (!"approved".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT,
                    "只有审核通过、待上架的题目可以上架");
        }
        LambdaUpdateWrapper<InterviewQuestion> update = new LambdaUpdateWrapper<>();
        update.eq(InterviewQuestion::getId, id)
                .eq(InterviewQuestion::getStatus, "approved")
                .set(InterviewQuestion::getStatus, "online")
                .set(InterviewQuestion::getUpdatedBy, principal.id());
        if (interviewQuestionMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "题目状态已变化，请刷新后重试");
        }
        audit(principal, "publish", id, Map.of("status", "online"), httpRequest);
        return new StatusResponse("online");
    }

    @Transactional
    public StatusResponse offline(Long id, AuthPrincipal principal, HttpServletRequest httpRequest) {
        InterviewQuestion target = requireQuestion(id);
        if (!"online".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "只有已上架题目可以下架");
        }
        LambdaUpdateWrapper<InterviewQuestion> update = new LambdaUpdateWrapper<>();
        update.eq(InterviewQuestion::getId, id)
                .eq(InterviewQuestion::getStatus, "online")
                .set(InterviewQuestion::getStatus, "offline")
                .set(InterviewQuestion::getUpdatedBy, principal.id());
        if (interviewQuestionMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "题目状态已变化，请刷新后重试");
        }
        audit(principal, "offline", id, Map.of("status", "offline"), httpRequest);
        return new StatusResponse("offline");
    }

    private void applyNormalized(InterviewQuestion question, Long directionId,
                                 NormalizedInterview normalized) {
        question.setDirectionId(directionId);
        question.setPosition(normalized.position());
        question.setDifficulty(normalized.difficulty());
        question.setRound(normalized.round());
        question.setQuestionText(normalized.questionText());
        question.setReferenceAnswer(normalized.referenceAnswer());
        question.setFollowUpHint(normalized.followUpHint());
    }

    private InterviewQuestionResponse toResponse(InterviewQuestion question,
                                                 DirectionOptionRow direction) {
        return new InterviewQuestionResponse(
                String.valueOf(question.getId()),
                String.valueOf(question.getDirectionId()),
                direction == null ? null : direction.getName(),
                question.getPosition(),
                question.getDifficulty(),
                question.getRound(),
                question.getQuestionText(),
                question.getReferenceAnswer(),
                question.getFollowUpHint(),
                question.getStatus(),
                toId(question.getCreatedBy()),
                toId(question.getUpdatedBy()),
                toId(question.getReviewedBy()),
                TimeUtil.toOffset(question.getReviewedAt()),
                question.getRejectReason(),
                TimeUtil.toOffset(question.getCreatedAt()),
                TimeUtil.toOffset(question.getUpdatedAt()));
    }

    private InterviewQuestion requireQuestion(Long id) {
        InterviewQuestion question = interviewQuestionMapper.selectById(id);
        if (question == null) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "面试题不存在");
        }
        return question;
    }

    private DirectionOptionRow requireDirection(Long directionId) {
        if (directionId == null) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "请选择所属方向");
        }
        DirectionOptionRow direction = optionsMapper.selectDirectionById(directionId);
        if (direction == null) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "所属方向不存在");
        }
        return direction;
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

    private void assertUpdatedAt(InterviewQuestion target, OffsetDateTime requested) {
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

    private Map<Long, DirectionOptionRow> toDirectionMap(List<DirectionOptionRow> directions) {
        Map<Long, DirectionOptionRow> map = new HashMap<>();
        for (DirectionOptionRow direction : directions) {
            map.put(direction.getId(), direction);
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
            log.warn("Failed to serialize interview question audit detail, action={}, questionId={}",
                    action, questionId);
        }
        auditLogService.record(principal.id(), action, "interview_question",
                String.valueOf(questionId), detailJson, request);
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