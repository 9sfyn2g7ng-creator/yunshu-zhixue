package com.yunshu.zhixue.modules.identity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.common.security.JwtService;
import com.yunshu.zhixue.common.security.RefreshTokenStore;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.identity.dto.AdminPasswordResetRequest;
import com.yunshu.zhixue.modules.identity.dto.AdminRoleResponse;
import com.yunshu.zhixue.modules.identity.dto.AdminUserCreateRequest;
import com.yunshu.zhixue.modules.identity.dto.AdminUserQuery;
import com.yunshu.zhixue.modules.identity.dto.AdminUserResponse;
import com.yunshu.zhixue.modules.identity.dto.AdminUserUpdateRequest;
import com.yunshu.zhixue.modules.identity.entity.AdminUser;
import com.yunshu.zhixue.modules.identity.enums.AdminRole;
import com.yunshu.zhixue.modules.identity.mapper.AdminUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台用户管理。角色固定三角色；所有写操作记录审计日志。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final String STATUS_ACTIVE = "active";
    private static final String STATUS_DISABLED = "disabled";
    private static final String ROLE_SUPER_ADMIN = "super_admin";

    private final AdminUserMapper adminUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenStore refreshTokenStore;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public PageResult<AdminUserResponse> list(AdminUserQuery query) {
        int page = query.page() <= 0 ? 1 : query.page();
        int pageSize = query.pageSize() <= 0 ? DEFAULT_PAGE_SIZE : Math.min(query.pageSize(), MAX_PAGE_SIZE);

        LambdaQueryWrapper<AdminUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.role())) {
            wrapper.eq(AdminUser::getRole, requireRole(query.role()).getValue());
        }
        if (StringUtils.hasText(query.status())) {
            requireStatus(query.status());
            wrapper.eq(AdminUser::getStatus, query.status());
        }
        wrapper.orderByDesc(AdminUser::getCreatedAt).orderByDesc(AdminUser::getId);

        Page<AdminUser> result = adminUserMapper.selectPage(new Page<>(page, pageSize), wrapper);
        List<AdminUserResponse> items = result.getRecords().stream()
                .map(this::toResponse)
                .toList();
        return PageResult.of(items, result.getTotal(), page, pageSize);
    }

    @Transactional
    public AdminUserResponse create(AdminUserCreateRequest request, AuthPrincipal principal,
                                    HttpServletRequest httpRequest) {
        String account = request.account().trim();
        if (account.isEmpty()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "登录账号不能为空");
        }
        String name = request.name().trim();
        if (name.isEmpty()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "显示名不能为空");
        }
        AdminRole role = requireRole(request.role());
        Long exists = adminUserMapper.selectCount(new LambdaQueryWrapper<AdminUser>()
                .eq(AdminUser::getAccount, account));
        if (exists != null && exists > 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "该登录账号已存在");
        }

        AdminUser adminUser = new AdminUser();
        adminUser.setAccount(account);
        adminUser.setPasswordHash(passwordEncoder.encode(request.password()));
        adminUser.setName(name);
        adminUser.setRole(role.getValue());
        adminUser.setStatus(STATUS_ACTIVE);
        try {
            adminUserMapper.insert(adminUser);
        } catch (DuplicateKeyException ex) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "该登录账号已存在");
        }

        AdminUser saved = adminUserMapper.selectById(adminUser.getId());
        Map<String, Object> detail = Map.of("account", account, "name", name, "role", role.getValue());
        audit(principal, "create", saved.getId(), detail, httpRequest);
        return toResponse(saved);
    }

    @Transactional
    public AdminUserResponse update(Long id, AdminUserUpdateRequest request, AuthPrincipal principal,
                                    HttpServletRequest httpRequest) {
        AdminUser target = require(id);
        assertUpdatedAt(target, request.updatedAt());

        String newName = request.name() == null ? null : request.name().trim();
        if (newName != null && newName.isEmpty()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "显示名不能为空");
        }
        String newRole = request.role() == null ? null : requireRole(request.role()).getValue();
        boolean nameChanged = newName != null && !newName.equals(target.getName());
        boolean roleChanged = newRole != null && !newRole.equals(target.getRole());

        if (!nameChanged && !roleChanged) {
            return toResponse(target);
        }
        if (roleChanged && ROLE_SUPER_ADMIN.equals(target.getRole())
                && STATUS_ACTIVE.equals(target.getStatus())
                && !ROLE_SUPER_ADMIN.equals(newRole)) {
            ensureAnotherActiveSuperAdmin(target.getId());
        }

        LambdaUpdateWrapper<AdminUser> update = new LambdaUpdateWrapper<>();
        update.eq(AdminUser::getId, id).eq(AdminUser::getUpdatedAt, target.getUpdatedAt());
        if (nameChanged) {
            update.set(AdminUser::getName, newName);
        }
        if (roleChanged) {
            update.set(AdminUser::getRole, newRole);
        }
        int affected = adminUserMapper.update(null, update);
        if (affected == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "数据已被修改，请刷新后重试");
        }

        AdminUser saved = adminUserMapper.selectById(id);
        Map<String, Object> detail = new LinkedHashMap<>();
        if (nameChanged) {
            detail.put("name", newName);
        }
        if (roleChanged) {
            detail.put("role", newRole);
        }
        audit(principal, "update", id, detail, httpRequest);
        return toResponse(saved);
    }

    @Transactional
    public void disable(Long id, AuthPrincipal principal, HttpServletRequest httpRequest) {
        AdminUser target = require(id);
        if (id.equals(principal.id())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "不能停用自己的账号");
        }
        if (!STATUS_ACTIVE.equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "该后台账号已停用");
        }
        if (ROLE_SUPER_ADMIN.equals(target.getRole())) {
            ensureAnotherActiveSuperAdmin(id);
        }

        LambdaUpdateWrapper<AdminUser> update = new LambdaUpdateWrapper<>();
        update.eq(AdminUser::getId, id)
                .eq(AdminUser::getStatus, STATUS_ACTIVE)
                .set(AdminUser::getStatus, STATUS_DISABLED);
        if (adminUserMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "账号状态已变化，请刷新后重试");
        }
        refreshTokenStore.revokeAllIssuedBeforeNow(JwtService.SCOPE_ADMIN, id);
        audit(principal, "disable", id, Map.of("status", STATUS_DISABLED), httpRequest);
    }

    @Transactional
    public void enable(Long id, AuthPrincipal principal, HttpServletRequest httpRequest) {
        AdminUser target = require(id);
        if (!STATUS_DISABLED.equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "只有已停用的账号可以启用");
        }

        LambdaUpdateWrapper<AdminUser> update = new LambdaUpdateWrapper<>();
        update.eq(AdminUser::getId, id)
                .eq(AdminUser::getStatus, STATUS_DISABLED)
                .set(AdminUser::getStatus, STATUS_ACTIVE);
        if (adminUserMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "账号状态已变化，请刷新后重试");
        }
        audit(principal, "enable", id, Map.of("status", STATUS_ACTIVE), httpRequest);
    }

    @Transactional
    public void resetPassword(Long id, AdminPasswordResetRequest request, AuthPrincipal principal,
                              HttpServletRequest httpRequest) {
        AdminUser target = require(id);

        AdminUser patch = new AdminUser();
        patch.setId(id);
        patch.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        adminUserMapper.updateById(patch);

        refreshTokenStore.revokeAllIssuedBeforeNow(JwtService.SCOPE_ADMIN, id);
        audit(principal, "reset_password", id, Map.of("account", target.getAccount()), httpRequest);
    }

    public List<AdminRoleResponse> roles() {
        return Arrays.stream(AdminRole.values())
                .map(role -> new AdminRoleResponse(role.getValue(), role.getLabel()))
                .toList();
    }

    private AdminUser require(Long id) {
        AdminUser adminUser = adminUserMapper.selectById(id);
        if (adminUser == null) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "后台用户不存在");
        }
        return adminUser;
    }

    private AdminRole requireRole(String role) {
        return AdminRole.fromValue(role)
                .orElseThrow(() -> BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "角色不合法"));
    }

    private void requireStatus(String status) {
        if (!STATUS_ACTIVE.equals(status) && !STATUS_DISABLED.equals(status)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "账号状态不合法");
        }
    }

    private void ensureAnotherActiveSuperAdmin(Long excludeId) {
        Long count = adminUserMapper.selectCount(new LambdaQueryWrapper<AdminUser>()
                .eq(AdminUser::getRole, ROLE_SUPER_ADMIN)
                .eq(AdminUser::getStatus, STATUS_ACTIVE)
                .ne(AdminUser::getId, excludeId));
        if (count == null || count == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT,
                    "不能停用或降级最后一个超级管理员");
        }
    }

    private void assertUpdatedAt(AdminUser target, OffsetDateTime requested) {
        if (target.getUpdatedAt() == null || requested == null) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "数据已被修改，请刷新后重试");
        }
        Instant actual = target.getUpdatedAt().atZone(TimeUtil.SHANGHAI).toInstant()
                .truncatedTo(ChronoUnit.MILLIS);
        Instant expected = requested.toInstant().truncatedTo(ChronoUnit.MILLIS);
        if (!actual.equals(expected)) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "数据已被修改，请刷新后重试");
        }
    }

    private void audit(AuthPrincipal principal, String action, Long targetId,
                       Map<String, Object> detail, HttpServletRequest request) {
        String detailJson = null;
        try {
            detailJson = objectMapper.writeValueAsString(detail);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize admin user audit detail, action={}, targetId={}", action, targetId);
        }
        auditLogService.record(principal.id(), action, "admin_user", String.valueOf(targetId),
                detailJson, request);
    }

    private AdminUserResponse toResponse(AdminUser adminUser) {
        return new AdminUserResponse(
                String.valueOf(adminUser.getId()),
                adminUser.getAccount(),
                adminUser.getName(),
                adminUser.getRole(),
                adminUser.getStatus(),
                TimeUtil.toOffset(adminUser.getLastLoginAt()),
                TimeUtil.toOffset(adminUser.getCreatedAt()),
                TimeUtil.toOffset(adminUser.getUpdatedAt()));
    }
}