package com.yunshu.zhixue.modules.identity.controller;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.identity.dto.OperationLogBatchDeleteRequest;
import com.yunshu.zhixue.modules.identity.dto.OperationLogDeleteResponse;
import com.yunshu.zhixue.modules.identity.dto.OperationLogQuery;
import com.yunshu.zhixue.modules.identity.dto.OperationLogResponse;
import com.yunshu.zhixue.modules.identity.dto.OperationLogRestoreResponse;
import com.yunshu.zhixue.modules.identity.service.OperationLogCommandService;
import com.yunshu.zhixue.modules.identity.service.OperationLogQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "后台操作日志")
@RestController
@RequestMapping("/api/v1/admin/operation-logs")
@RequiredArgsConstructor
public class AdminOperationLogController {

    private final OperationLogQueryService operationLogQueryService;
    private final OperationLogCommandService operationLogCommandService;

    @Operation(summary = "操作日志列表（仅超级管理员，只读，保留 180 天）")
    @GetMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN_SUPER_ADMIN')")
    public ApiResponse<List<OperationLogResponse>> list(
            @RequestParam(name = "admin_user_id", required = false) Long adminUserId,
            @RequestParam(name = "object_type", required = false) String objectType,
            @RequestParam(name = "object_id", required = false) String objectId,
            @RequestParam(name = "date_from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(name = "date_to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) Boolean deleted,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize) {
        PageResult<OperationLogResponse> result = operationLogQueryService.query(
                new OperationLogQuery(adminUserId, objectType, objectId, dateFrom, dateTo, deleted,
                        page, pageSize));
        return ApiResponse.page(result.items(), result.total(), result.page(), result.pageSize());
    }

    @Operation(summary = "批量软删除操作日志（仅超级管理员；删除记录不可再删除）")
    @PostMapping("/batch-delete")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_SUPER_ADMIN')")
    public ApiResponse<OperationLogDeleteResponse> batchDelete(
            @Valid @RequestBody OperationLogBatchDeleteRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        List<Long> ids = request.ids().stream()
                .map(id -> {
                    try {
                        return Long.valueOf(id);
                    } catch (NumberFormatException ex) {
                        throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "日志 ID 不合法");
                    }
                })
                .toList();
        int deletedCount = operationLogCommandService.batchSoftDelete(ids, principal, httpRequest);
        return ApiResponse.ok(new OperationLogDeleteResponse(deletedCount));
    }

    @Operation(summary = "批量恢复已删除操作日志（仅超级管理员；恢复动作写审计日志）")
    @PostMapping("/batch-restore")
    @PreAuthorize("hasAuthority('ROLE_ADMIN_SUPER_ADMIN')")
    public ApiResponse<OperationLogRestoreResponse> batchRestore(
            @Valid @RequestBody OperationLogBatchDeleteRequest request,
            @AuthenticationPrincipal AuthPrincipal principal,
            HttpServletRequest httpRequest) {
        List<Long> ids = request.ids().stream()
                .map(id -> {
                    try {
                        return Long.valueOf(id);
                    } catch (NumberFormatException ex) {
                        throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "日志 ID 不合法");
                    }
                })
                .toList();
        int restoredCount = operationLogCommandService.batchRestore(ids, principal, httpRequest);
        return ApiResponse.ok(new OperationLogRestoreResponse(restoredCount));
    }
}