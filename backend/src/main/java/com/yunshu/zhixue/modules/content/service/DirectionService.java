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
import com.yunshu.zhixue.modules.content.dto.DirectionQuery;
import com.yunshu.zhixue.modules.content.dto.DirectionRequest;
import com.yunshu.zhixue.modules.content.dto.DirectionResponse;
import com.yunshu.zhixue.modules.content.dto.OrderRequest;
import com.yunshu.zhixue.modules.content.dto.ReviewRequest;
import com.yunshu.zhixue.modules.content.dto.StatusResponse;
import com.yunshu.zhixue.modules.content.entity.LearningDirection;
import com.yunshu.zhixue.modules.content.mapper.ContentQueryMapper;
import com.yunshu.zhixue.modules.content.mapper.LearningDirectionMapper;
import com.yunshu.zhixue.modules.content.mapper.row.ContentDirectionRow;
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
public class DirectionService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> STATUSES = Set.of("draft", "pending", "approved", "online", "offline");

    private final LearningDirectionMapper directionMapper;
    private final ContentQueryMapper queryMapper;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public PageResult<DirectionResponse> list(DirectionQuery query) {
        PageWindow window = PageWindow.of(query.page(), query.pageSize());
        String status = normalizeStatus(query.status());
        String keyword = StringUtils.hasText(query.keyword()) ? query.keyword().trim() : null;
        long total = queryMapper.countDirections(status, keyword);
        List<DirectionResponse> items = queryMapper
                .selectDirections(status, keyword, window.offset(), window.pageSize())
                .stream().map(this::toResponse).toList();
        return PageResult.of(items, total, window.page(), window.pageSize());
    }

    public DirectionResponse detail(Long id) {
        ContentDirectionRow row = queryMapper.selectDirectionById(id);
        if (row == null) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "方向不存在");
        }
        return toResponse(row);
    }

    @Transactional
    public DirectionResponse create(DirectionRequest request, AuthPrincipal principal,
                                    HttpServletRequest httpRequest) {
        String name = request.name().trim();
        assertNameUnique(name, null);
        LearningDirection direction = new LearningDirection();
        direction.setName(name);
        direction.setDescription(trimToNull(request.description()));
        direction.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        direction.setStatus("draft");
        direction.setCreatedBy(principal.id());
        direction.setUpdatedBy(principal.id());
        try {
            directionMapper.insert(direction);
        } catch (DuplicateKeyException ex) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "方向名称已存在");
        }
        audit(principal, "create", direction.getId(), Map.of("status", "draft"), httpRequest);
        return detail(direction.getId());
    }

    @Transactional
    public DirectionResponse update(Long id, DirectionRequest request, AuthPrincipal principal,
                                    HttpServletRequest httpRequest) {
        LearningDirection target = requireDirection(id);
        assertUpdatedAt(target, request.updatedAt());
        String name = request.name().trim();
        assertNameUnique(name, id);

        String nextStatus = Set.of("pending", "approved", "online").contains(target.getStatus())
                ? "draft" : target.getStatus();
        LambdaUpdateWrapper<LearningDirection> update = new LambdaUpdateWrapper<>();
        update.eq(LearningDirection::getId, id)
                .eq(LearningDirection::getUpdatedAt, target.getUpdatedAt())
                .set(LearningDirection::getName, name)
                .set(LearningDirection::getDescription, trimToNull(request.description()))
                .set(LearningDirection::getSortOrder,
                        request.sortOrder() == null ? target.getSortOrder() : request.sortOrder())
                .set(LearningDirection::getRejectReason, null)
                .set(LearningDirection::getUpdatedBy, principal.id());
        if (!nextStatus.equals(target.getStatus())) {
            update.set(LearningDirection::getStatus, nextStatus);
        }
        try {
            if (directionMapper.update(null, update) == 0) {
                throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "数据已被修改，请刷新后重试");
            }
        } catch (DuplicateKeyException ex) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "方向名称已存在");
        }
        audit(principal, "update", id, Map.of("status", nextStatus), httpRequest);
        return detail(id);
    }

    @Transactional
    public StatusResponse submitReview(Long id, AuthPrincipal principal, HttpServletRequest request) {
        LearningDirection target = requireDirection(id);
        if (!"draft".equals(target.getStatus()) && !"offline".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT,
                    "只有草稿或已下架方向可以提交审核");
        }
        LambdaUpdateWrapper<LearningDirection> update = new LambdaUpdateWrapper<>();
        update.eq(LearningDirection::getId, id)
                .eq(LearningDirection::getStatus, target.getStatus())
                .set(LearningDirection::getStatus, "pending")
                .set(LearningDirection::getRejectReason, null)
                .set(LearningDirection::getUpdatedBy, principal.id());
        if (directionMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "方向状态已变化，请刷新后重试");
        }
        audit(principal, "submit_review", id, Map.of("status", "pending"), request);
        return new StatusResponse("pending");
    }

    @Transactional
    public StatusResponse review(Long id, ReviewRequest request, AuthPrincipal principal,
                                 HttpServletRequest httpRequest) {
        LearningDirection target = requireDirection(id);
        if (!"pending".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "只有待审核方向可以审核");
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
        LambdaUpdateWrapper<LearningDirection> update = new LambdaUpdateWrapper<>();
        update.eq(LearningDirection::getId, id)
                .eq(LearningDirection::getStatus, "pending")
                .set(LearningDirection::getStatus, nextStatus)
                .set(LearningDirection::getReviewedBy, principal.id())
                .set(LearningDirection::getReviewedAt, LocalDateTime.now(TimeUtil.SHANGHAI))
                .set(LearningDirection::getRejectReason, reason)
                .set(LearningDirection::getUpdatedBy, principal.id());
        if (directionMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "方向状态已变化，请刷新后重试");
        }
        audit(principal, "review", id, Map.of("decision", decision, "status", nextStatus), httpRequest);
        return new StatusResponse(nextStatus);
    }

    @Transactional
    public StatusResponse publish(Long id, AuthPrincipal principal, HttpServletRequest request) {
        LearningDirection target = requireDirection(id);
        if (!"approved".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT,
                    "只有审核通过、待上架的方向可以上架");
        }
        LambdaUpdateWrapper<LearningDirection> update = new LambdaUpdateWrapper<>();
        update.eq(LearningDirection::getId, id)
                .eq(LearningDirection::getStatus, "approved")
                .set(LearningDirection::getStatus, "online")
                .set(LearningDirection::getUpdatedBy, principal.id());
        if (directionMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "方向状态已变化，请刷新后重试");
        }
        audit(principal, "publish", id, Map.of("status", "online"), request);
        return new StatusResponse("online");
    }

    @Transactional
    public StatusResponse offline(Long id, AuthPrincipal principal, HttpServletRequest request) {
        LearningDirection target = requireDirection(id);
        if (!"online".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "只有已上架方向可以下架");
        }
        LambdaUpdateWrapper<LearningDirection> update = new LambdaUpdateWrapper<>();
        update.eq(LearningDirection::getId, id)
                .eq(LearningDirection::getStatus, "online")
                .set(LearningDirection::getStatus, "offline")
                .set(LearningDirection::getUpdatedBy, principal.id());
        if (directionMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "方向状态已变化，请刷新后重试");
        }
        audit(principal, "offline", id, Map.of("status", "offline"), request);
        return new StatusResponse("offline");
    }

    @Transactional
    public void order(OrderRequest request, AuthPrincipal principal, HttpServletRequest httpRequest) {
        for (OrderRequest.OrderItem item : request.items()) {
            requireDirection(item.id());
            directionMapper.update(null, new LambdaUpdateWrapper<LearningDirection>()
                    .eq(LearningDirection::getId, item.id())
                    .set(LearningDirection::getSortOrder, item.sortOrder())
                    .set(LearningDirection::getUpdatedBy, principal.id()));
        }
        audit(principal, "update", null,
                Map.of("order_items", request.items().size()), httpRequest);
    }

    private LearningDirection requireDirection(Long id) {
        LearningDirection direction = directionMapper.selectById(id);
        if (direction == null) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "方向不存在");
        }
        return direction;
    }

    private void assertNameUnique(String name, Long excludeId) {
        Long count = directionMapper.selectCount(new LambdaQueryWrapper<LearningDirection>()
                .eq(LearningDirection::getName, name)
                .ne(excludeId != null, LearningDirection::getId, excludeId));
        if (count != null && count > 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "方向名称已存在");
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

    private void assertUpdatedAt(LearningDirection target, OffsetDateTime requested) {
        if (target.getUpdatedAt() == null || requested == null) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "缺少更新时间，请刷新后重试");
        }
        Instant actual = target.getUpdatedAt().atZone(TimeUtil.SHANGHAI).toInstant()
                .truncatedTo(ChronoUnit.MILLIS);
        if (!actual.equals(requested.toInstant().truncatedTo(ChronoUnit.MILLIS))) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "数据已被修改，请刷新后重试");
        }
    }

    private DirectionResponse toResponse(ContentDirectionRow row) {
        return new DirectionResponse(
                String.valueOf(row.getId()), row.getName(), row.getDescription(), row.getStatus(),
                row.getSortOrder() == null ? 0 : row.getSortOrder(),
                row.getStageCount() == null ? 0 : row.getStageCount(),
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
            log.warn("Failed to serialize direction audit detail, action={}", action);
        }
        auditLogService.record(principal.id(), action, "learning_direction",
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