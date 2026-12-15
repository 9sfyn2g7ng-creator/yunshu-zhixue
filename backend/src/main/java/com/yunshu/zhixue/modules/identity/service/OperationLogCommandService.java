package com.yunshu.zhixue.modules.identity.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.identity.entity.OperationLog;
import com.yunshu.zhixue.modules.identity.mapper.OperationLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 操作日志写操作。当前只支持超管批量软删除；删除记录不可再删除。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OperationLogCommandService {

    private static final int RETENTION_DAYS = 180;
    private static final String ACTION_DELETE_LOG = "delete_operation_log";
    private static final String ACTION_RESTORE_LOG = "restore_operation_log";
    private static final Set<String> PROTECTED_ACTIONS = Set.of(ACTION_DELETE_LOG, ACTION_RESTORE_LOG);

    private final OperationLogMapper operationLogMapper;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    @Transactional
    public int batchSoftDelete(List<Long> ids, AuthPrincipal principal, HttpServletRequest httpRequest) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }

        List<OperationLog> logs = operationLogMapper.selectBatchIds(ids);
        boolean containsProtectedRecord = logs.stream()
                .anyMatch(log -> PROTECTED_ACTIONS.contains(log.getAction()));
        if (containsProtectedRecord) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "删除 / 恢复记录不可再操作");
        }

        LocalDateTime now = LocalDateTime.now(TimeUtil.SHANGHAI);
        LocalDateTime cutoff = now.minusDays(RETENTION_DAYS);
        LambdaUpdateWrapper<OperationLog> update = new LambdaUpdateWrapper<>();
        update.in(OperationLog::getId, ids)
                .isNull(OperationLog::getDeletedAt)
                .ge(OperationLog::getCreatedAt, cutoff)
                .set(OperationLog::getDeletedAt, now)
                .set(OperationLog::getDeletedBy, principal.id());
        int affected = operationLogMapper.update(null, update);
        if (affected == 0) {
            return 0;
        }
        audit(ACTION_DELETE_LOG, affected, ids, principal, httpRequest);
        return affected;
    }

    @Transactional
    public int batchRestore(List<Long> ids, AuthPrincipal principal, HttpServletRequest httpRequest) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }

        List<OperationLog> logs = operationLogMapper.selectBatchIds(ids);
        boolean containsProtectedRecord = logs.stream()
                .anyMatch(log -> PROTECTED_ACTIONS.contains(log.getAction()));
        if (containsProtectedRecord) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "删除 / 恢复记录不可再操作");
        }

        LocalDateTime now = LocalDateTime.now(TimeUtil.SHANGHAI);
        LocalDateTime cutoff = now.minusDays(RETENTION_DAYS);
        LambdaUpdateWrapper<OperationLog> update = new LambdaUpdateWrapper<>();
        update.in(OperationLog::getId, ids)
                .isNotNull(OperationLog::getDeletedAt)
                .ge(OperationLog::getCreatedAt, cutoff)
                .set(OperationLog::getDeletedAt, null)
                .set(OperationLog::getDeletedBy, null);
        int affected = operationLogMapper.update(null, update);
        if (affected > 0) {
            audit(ACTION_RESTORE_LOG, affected, ids, principal, httpRequest);
        }
        return affected;
    }

    private void audit(String action, int count, List<Long> ids, AuthPrincipal principal,
                       HttpServletRequest httpRequest) {
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("count", count);
        detail.put("ids", ids.stream().map(String::valueOf).toList());
        String detailJson = null;
        try {
            detailJson = objectMapper.writeValueAsString(detail);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize operation log action detail, action={}", action);
        }
        auditLogService.record(principal.id(), action, "operation_log", null, detailJson, httpRequest);
    }
}