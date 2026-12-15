package com.yunshu.zhixue.modules.content.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.content.dto.OrderRequest;
import com.yunshu.zhixue.modules.content.dto.ReviewRequest;
import com.yunshu.zhixue.modules.content.dto.StageQuery;
import com.yunshu.zhixue.modules.content.dto.StageRequest;
import com.yunshu.zhixue.modules.content.dto.StageResponse;
import com.yunshu.zhixue.modules.content.dto.StatusResponse;
import com.yunshu.zhixue.modules.content.entity.LearningDirection;
import com.yunshu.zhixue.modules.content.entity.LearningStage;
import com.yunshu.zhixue.modules.content.mapper.ContentQueryMapper;
import com.yunshu.zhixue.modules.content.mapper.LearningDirectionMapper;
import com.yunshu.zhixue.modules.content.mapper.LearningStageMapper;
import com.yunshu.zhixue.modules.content.mapper.row.ContentStageRow;
import com.yunshu.zhixue.modules.identity.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class StageService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> STATUSES = Set.of("draft", "pending", "approved", "online", "offline");

    private final LearningStageMapper stageMapper;
    private final LearningDirectionMapper directionMapper;
    private final ContentQueryMapper queryMapper;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public PageResult<StageResponse> list(StageQuery query) {
        PageWindow window = PageWindow.of(query.page(), query.pageSize());
        String status = normalizeStatus(query.status());
        String keyword = StringUtils.hasText(query.keyword()) ? query.keyword().trim() : null;
        long total = queryMapper.countStages(status, query.directionId(), keyword);
        List<StageResponse> items = queryMapper
                .selectStages(status, query.directionId(), keyword, window.offset(), window.pageSize())
                .stream().map(this::toResponse).toList();
        return PageResult.of(items, total, window.page(), window.pageSize());
    }

    public StageResponse detail(Long id) {
        ContentStageRow row = queryMapper.selectStageById(id);
        if (row == null) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "阶段不存在");
        }
        return toResponse(row);
    }

    @Transactional
    public StageResponse create(StageRequest request, AuthPrincipal principal,
                                HttpServletRequest httpRequest) {
        requireDirection(request.directionId());
        String name = request.name().trim();
        assertNameUnique(request.directionId(), name, null);
        LearningStage stage = new LearningStage();
        stage.setDirectionId(request.directionId());
        stage.setName(name);
        stage.setDescription(trimToNull(request.description()));
        stage.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        stage.setStatus("draft");
        stage.setCreatedBy(principal.id());
        stage.setUpdatedBy(principal.id());
        try {
            stageMapper.insert(stage);
        } catch (DuplicateKeyException ex) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "同一方向下阶段名称已存在");
        }
        audit(principal, "create", stage.getId(), Map.of("status", "draft"), httpRequest);
        return detail(stage.getId());
    }

    @Transactional
    public StageResponse update(Long id, StageRequest request, AuthPrincipal principal,
                                HttpServletRequest httpRequest) {
        LearningStage target = requireStage(id);
        assertUpdatedAt(target, request.updatedAt());
        requireDirection(request.directionId());
        String name = request.name().trim();
        assertNameUnique(request.directionId(), name, id);

        String nextStatus = Set.of("pending", "approved", "online").contains(target.getStatus())
                ? "draft" : target.getStatus();
        LambdaUpdateWrapper<LearningStage> update = new LambdaUpdateWrapper<>();
        update.eq(LearningStage::getId, id)
                .eq(LearningStage::getUpdatedAt, target.getUpdatedAt())
                .set(LearningStage::getDirectionId, request.directionId())
                .set(LearningStage::getName, name)
                .set(LearningStage::getDescription, trimToNull(request.description()))
                .set(LearningStage::getSortOrder,
                        request.sortOrder() == null ? target.getSortOrder() : request.sortOrder())
                .set(LearningStage::getRejectReason, null)
                .set(LearningStage::getUpdatedBy, principal.id());
        if (!nextStatus.equals(target.getStatus())) {
            update.set(LearningStage::getStatus, nextStatus);
        }
        try {
            if (stageMapper.update(null, update) == 0) {
                throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "数据已被修改，请刷新后重试");
            }
        } catch (DuplicateKeyException ex) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "同一方向下阶段名称已存在");
        }
        audit(principal, "update", id, Map.of("status", nextStatus), httpRequest);
        return detail(id);
    }

    @Transactional
    public StatusResponse submitReview(Long id, AuthPrincipal principal, HttpServletRequest request) {
        LearningStage target = requireStage(id);
        if (!"draft".equals(target.getStatus()) && !"offline".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT,
                    "只有草稿或已下架阶段可以提交审核");
        }
        LambdaUpdateWrapper<LearningStage> update = new LambdaUpdateWrapper<>();
        update.eq(LearningStage::getId, id)
                .eq(LearningStage::getStatus, target.getStatus())
                .set(LearningStage::getStatus, "pending")
                .set(LearningStage::getRejectReason, null)
                .set(LearningStage::getUpdatedBy, principal.id());
        if (stageMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "阶段状态已变化，请刷新后重试");
        }
        audit(principal, "submit_review", id, Map.of("status", "pending"), request);
        return new StatusResponse("pending");
    }

    @Transactional
    public StatusResponse review(Long id, ReviewRequest request, AuthPrincipal principal,
                                 HttpServletRequest httpRequest) {
        LearningStage target = requireStage(id);
        if (!"pending".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "只有待审核阶段可以审核");
        }
        String decision = normalizeDecision(request.decision());
        String nextStatus = "approve".equals(decision) ? "approved" : "draft";
        String reason = null;
        if ("reject".equals(decision)) {
            if (!StringUtils.hasText(request.reason())) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "驳回时必须填写原因");
            }
            reason = request.reason().trim();
        }
        LambdaUpdateWrapper<LearningStage> update = new LambdaUpdateWrapper<>();
        update.eq(LearningStage::getId, id)
                .eq(LearningStage::getStatus, "pending")
                .set(LearningStage::getStatus, nextStatus)
                .set(LearningStage::getReviewedBy, principal.id())
                .set(LearningStage::getReviewedAt, LocalDateTime.now(TimeUtil.SHANGHAI))
                .set(LearningStage::getRejectReason, reason)
                .set(LearningStage::getUpdatedBy, principal.id());
        if (stageMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "阶段状态已变化，请刷新后重试");
        }
        audit(principal, "review", id, Map.of("decision", decision, "status", nextStatus), httpRequest);
        return new StatusResponse(nextStatus);
    }

    @Transactional
    public StatusResponse publish(Long id, AuthPrincipal principal, HttpServletRequest request) {
        LearningStage target = requireStage(id);
        if (!"approved".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT,
                    "只有审核通过、待上架的阶段可以上架");
        }
        LambdaUpdateWrapper<LearningStage> update = new LambdaUpdateWrapper<>();
        update.eq(LearningStage::getId, id)
                .eq(LearningStage::getStatus, "approved")
                .set(LearningStage::getStatus, "online")
                .set(LearningStage::getUpdatedBy, principal.id());
        if (stageMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "阶段状态已变化，请刷新后重试");
        }
        audit(principal, "publish", id, Map.of("status", "online"), request);
        return new StatusResponse("online");
    }

    @Transactional
    public StatusResponse offline(Long id, AuthPrincipal principal, HttpServletRequest request) {
        LearningStage target = requireStage(id);
        if (!"online".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "只有已上架阶段可以下架");
        }
        LambdaUpdateWrapper<LearningStage> update = new LambdaUpdateWrapper<>();
        update.eq(LearningStage::getId, id)
                .eq(LearningStage::getStatus, "online")
                .set(LearningStage::getStatus, "offline")
                .set(LearningStage::getUpdatedBy, principal.id());
        if (stageMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "阶段状态已变化，请刷新后重试");
        }
        audit(principal, "offline", id, Map.of("status", "offline"), request);
        return new StatusResponse("offline");
    }

    @Transactional
    public void order(OrderRequest request, AuthPrincipal principal, HttpServletRequest httpRequest) {
        Long directionId = null;
        for (OrderRequest.OrderItem item : request.items()) {
            LearningStage stage = requireStage(item.id());
            if (directionId == null) {
                directionId = stage.getDirectionId();
            } else if (!directionId.equals(stage.getDirectionId())) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                        "只能在同一方向内调整阶段排序");
            }
            stageMapper.update(null, new LambdaUpdateWrapper<LearningStage>()
                    .eq(LearningStage::getId, item.id())
                    .set(LearningStage::getSortOrder, item.sortOrder())
                    .set(LearningStage::getUpdatedBy, principal.id()));
        }
        audit(principal, "update", null,
                Map.of("order_items", request.items().size()), httpRequest);
    }

    private LearningStage requireStage(Long id) {
        LearningStage stage = stageMapper.selectById(id);
        if (stage == null) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "阶段不存在");
        }
        return stage;
    }

    private void requireDirection(Long directionId) {
        LearningDirection direction = directionMapper.selectById(directionId);
        if (direction == null) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "所属方向不存在");
        }
    }

    private void assertNameUnique(Long directionId, String name, Long excludeId) {
        Long count = stageMapper.selectCount(new LambdaQueryWrapper<LearningStage>()
                .eq(LearningStage::getDirectionId, directionId)
                .eq(LearningStage::getName, name)
                .ne(excludeId != null, LearningStage::getId, excludeId));
        if (count != null && count > 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "同一方向下阶段名称已存在");
        }
    }

    private String normalizeStatus(String status) {
        if (!StringUtils.hasText(status) || "all".equals(status)) {
            return null;
        }
        if (!STATUSES.contains(status)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "内容状态不合法");
        }
        return status;
    }

    private String normalizeDecision(String decision) {
        if ("approve".equals(decision) || "reject".equals(decision)) {
            return decision;
        }
        throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "审核结果不合法");
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private void assertUpdatedAt(LearningStage target, OffsetDateTime requested) {
        if (target.getUpdatedAt() == null || requested == null) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "缺少更新时间，请刷新后重试");
        }
        Instant actual = target.getUpdatedAt().atZone(TimeUtil.SHANGHAI).toInstant()
                .truncatedTo(ChronoUnit.MILLIS);
        if (!actual.equals(requested.toInstant().truncatedTo(ChronoUnit.MILLIS))) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "数据已被修改，请刷新后重试");
        }
    }

    private StageResponse toResponse(ContentStageRow row) {
        return new StageResponse(
                String.valueOf(row.getId()), String.valueOf(row.getDirectionId()),
                row.getDirectionName(), row.getName(), row.getDescription(), row.getStatus(),
                row.getSortOrder() == null ? 0 : row.getSortOrder(),
                row.getCourseCount() == null ? 0 : row.getCourseCount(),
                toId(row.getCreatedBy()), toId(row.getUpdatedBy()), toId(row.getReviewedBy()),
                TimeUtil.toOffset(row.getReviewedAt()), row.getRejectReason(),
                TimeUtil.toOffset(row.getCreatedAt()), TimeUtil.toOffset(row.getUpdatedAt()));
    }

    private String toId(Long id) {
        return id == null ? null : String.valueOf(id);
    }

    private void audit(AuthPrincipal principal, String action, Long objectId,
                       Map<String, Object> detail, HttpServletRequest request) {
        String detailJson = null;
        try {
            detailJson = objectMapper.writeValueAsString(detail);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize stage audit detail, action={}", action);
        }
        auditLogService.record(principal.id(), action, "learning_stage",
                objectId == null ? null : String.valueOf(objectId), detailJson, request);
    }

    private record PageWindow(int page, int pageSize, int offset) {

        static PageWindow of(int page, int pageSize) {
            int normalizedPage = page <= 0 ? 1 : page;
            int normalizedSize = pageSize <= 0
                    ? DEFAULT_PAGE_SIZE
                    : Math.min(pageSize, MAX_PAGE_SIZE);
            return new PageWindow(normalizedPage, normalizedSize,
                    (normalizedPage - 1) * normalizedSize);
        }
    }
}