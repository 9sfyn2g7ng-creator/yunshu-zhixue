package com.yunshu.zhixue.modules.identity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.identity.dto.OperationLogQuery;
import com.yunshu.zhixue.modules.identity.dto.OperationLogResponse;
import com.yunshu.zhixue.modules.identity.entity.AdminUser;
import com.yunshu.zhixue.modules.identity.entity.OperationLog;
import com.yunshu.zhixue.modules.identity.mapper.AdminUserMapper;
import com.yunshu.zhixue.modules.identity.mapper.OperationLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 后台操作日志只读查询。只返回最近 180 天，不提供删除 / 修改 / 导出。
 */
@Service
@RequiredArgsConstructor
public class OperationLogQueryService {

    private static final int RETENTION_DAYS = 180;
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private final OperationLogMapper operationLogMapper;
    private final AdminUserMapper adminUserMapper;

    public PageResult<OperationLogResponse> query(OperationLogQuery query) {
        int page = query.page() <= 0 ? 1 : query.page();
        int pageSize = query.pageSize() <= 0 ? DEFAULT_PAGE_SIZE : Math.min(query.pageSize(), MAX_PAGE_SIZE);

        LocalDateTime now = LocalDateTime.now(TimeUtil.SHANGHAI);
        LocalDateTime cutoff = now.minusDays(RETENTION_DAYS);
        LocalDateTime from = cutoff;
        if (query.dateFrom() != null) {
            LocalDateTime requested = query.dateFrom().atStartOfDay();
            if (requested.isAfter(cutoff)) {
                from = requested;
            }
        }
        LocalDateTime to = query.dateTo() == null ? null : query.dateTo().plusDays(1).atStartOfDay();
        if (to != null && !to.isAfter(from)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "结束日期不能早于开始日期");
        }

        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        if (Boolean.TRUE.equals(query.deleted())) {
            wrapper.isNotNull(OperationLog::getDeletedAt);
        } else {
            wrapper.isNull(OperationLog::getDeletedAt);
        }
        wrapper.ge(OperationLog::getCreatedAt, from);
        if (to != null) {
            wrapper.lt(OperationLog::getCreatedAt, to);
        }
        if (query.adminUserId() != null) {
            wrapper.eq(OperationLog::getAdminUserId, query.adminUserId());
        }
        if (StringUtils.hasText(query.objectType())) {
            wrapper.eq(OperationLog::getObjectType, query.objectType().trim());
        }
        if (StringUtils.hasText(query.objectId())) {
            wrapper.eq(OperationLog::getObjectId, query.objectId().trim());
        }
        wrapper.orderByDesc(OperationLog::getCreatedAt).orderByDesc(OperationLog::getId);

        Page<OperationLog> result = operationLogMapper.selectPage(new Page<>(page, pageSize), wrapper);

        Set<Long> adminIds = result.getRecords().stream()
                .flatMap(log -> java.util.stream.Stream.of(log.getAdminUserId(), log.getDeletedBy()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, AdminUser> admins = adminIds.isEmpty()
                ? Map.of()
                : adminUserMapper.selectBatchIds(adminIds).stream()
                        .collect(Collectors.toMap(AdminUser::getId, admin -> admin));

        List<OperationLogResponse> items = result.getRecords().stream()
                .map(log -> toResponse(log, admins.get(log.getAdminUserId()),
                        log.getDeletedBy() == null ? null : admins.get(log.getDeletedBy())))
                .toList();
        return PageResult.of(items, result.getTotal(), page, pageSize);
    }

    private OperationLogResponse toResponse(OperationLog log, AdminUser admin, AdminUser deletedByAdmin) {
        return new OperationLogResponse(
                String.valueOf(log.getId()),
                log.getAdminUserId() == null ? null : String.valueOf(log.getAdminUserId()),
                admin == null ? null : admin.getName(),
                admin == null ? null : admin.getAccount(),
                log.getAction(),
                log.getObjectType(),
                log.getObjectId(),
                log.getDetail(),
                log.getRequestId(),
                log.getIp(),
                TimeUtil.toOffset(log.getCreatedAt()),
                TimeUtil.toOffset(log.getDeletedAt()),
                log.getDeletedBy() == null ? null : String.valueOf(log.getDeletedBy()),
                deletedByAdmin == null ? null : deletedByAdmin.getName());
    }
}