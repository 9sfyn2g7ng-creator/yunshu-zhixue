package com.yunshu.zhixue.modules.identity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.redis.RateLimiter;
import com.yunshu.zhixue.common.security.IssuedToken;
import com.yunshu.zhixue.common.security.JwtService;
import com.yunshu.zhixue.common.security.RefreshTokenStore;
import com.yunshu.zhixue.common.security.TokenCookieService;
import com.yunshu.zhixue.common.security.TokenPayload;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.common.web.RequestUtil;
import com.yunshu.zhixue.modules.identity.dto.AdminLoginRequest;
import com.yunshu.zhixue.modules.identity.dto.AdminProfileResponse;
import com.yunshu.zhixue.modules.identity.dto.AdminSessionResponse;
import com.yunshu.zhixue.modules.identity.dto.TokenResponse;
import com.yunshu.zhixue.modules.identity.entity.AdminUser;
import com.yunshu.zhixue.modules.identity.mapper.AdminUserMapper;
import com.yunshu.zhixue.modules.system.service.SystemSettingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 后台认证：独立登录入口、独立 token 域与 refresh Cookie。
 */
@Service
@RequiredArgsConstructor
public class AdminAuthService {

    private static final String TOKEN_TYPE = "bearer";

    private final AdminUserMapper adminUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenStore refreshTokenStore;
    private final TokenCookieService cookieService;
    private final RateLimiter rateLimiter;
    private final AuditLogService auditLogService;
    private final SystemSettingService systemSettingService;

    @Transactional
    public AdminSessionResponse login(AdminLoginRequest request, HttpServletRequest httpRequest,
                                      HttpServletResponse httpResponse) {
        String account = request.account().trim();
        String failureKey = loginFailureKey(account, RequestUtil.clientIp(httpRequest));
        int loginFailLimit = systemSettingService.loginFailLimit();
        Duration loginFailWindow = Duration.ofMinutes(systemSettingService.loginFailWindowMinutes());
        rateLimiter.assertBelow(failureKey, loginFailLimit, ErrorCode.AUTH_RATE_LIMITED,
                "登录失败次数过多，请稍后再试");

        AdminUser admin = findByAccount(account);
        if (admin == null || !passwordEncoder.matches(request.password(), admin.getPasswordHash())) {
            rateLimiter.increment(failureKey, loginFailWindow);
            throw BusinessException.unauthorized(ErrorCode.AUTH_INVALID_CREDENTIALS, "账号或密码不正确");
        }
        if (!"active".equals(admin.getStatus())) {
            throw BusinessException.forbidden(ErrorCode.ADMIN_ACCOUNT_DISABLED, "后台账号已被停用");
        }

        rateLimiter.clear(failureKey);
        AdminUser patch = new AdminUser();
        patch.setId(admin.getId());
        patch.setLastLoginAt(LocalDateTime.now(TimeUtil.SHANGHAI));
        adminUserMapper.updateById(patch);
        admin.setLastLoginAt(patch.getLastLoginAt());

        auditLogService.record(admin.getId(), "login", "admin_user", String.valueOf(admin.getId()),
                null, httpRequest);

        String accessToken = issueAccessAndRefresh(admin, httpResponse);
        return new AdminSessionResponse(accessToken, TOKEN_TYPE, jwtService.accessTtlSeconds(),
                toProfile(admin));
    }

    public TokenResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = cookieService.readRefreshCookie(request, JwtService.SCOPE_ADMIN);
        if (refreshToken == null) {
            throw BusinessException.unauthorized(ErrorCode.AUTH_REFRESH_INVALID, "登录状态已失效，请重新登录");
        }

        TokenPayload payload;
        try {
            payload = jwtService.parseRefreshToken(refreshToken, JwtService.SCOPE_ADMIN);
        } catch (RuntimeException ex) {
            cookieService.clearRefreshCookie(response, JwtService.SCOPE_ADMIN);
            throw BusinessException.unauthorized(ErrorCode.AUTH_REFRESH_INVALID, "登录状态已失效，请重新登录");
        }

        if (refreshTokenStore.isIssuedBeforeRevokeCutoff(
                JwtService.SCOPE_ADMIN, payload.userId(), payload.issuedAt())) {
            cookieService.clearRefreshCookie(response, JwtService.SCOPE_ADMIN);
            throw BusinessException.unauthorized(ErrorCode.AUTH_REFRESH_INVALID, "登录状态已失效，请重新登录");
        }

        Long userId = refreshTokenStore.consume(JwtService.SCOPE_ADMIN, payload.jti());
        if (userId == null) {
            cookieService.clearRefreshCookie(response, JwtService.SCOPE_ADMIN);
            throw BusinessException.unauthorized(ErrorCode.AUTH_REFRESH_INVALID, "登录状态已失效，请重新登录");
        }

        AdminUser admin = adminUserMapper.selectById(userId);
        if (admin == null) {
            cookieService.clearRefreshCookie(response, JwtService.SCOPE_ADMIN);
            throw BusinessException.unauthorized(ErrorCode.AUTH_REFRESH_INVALID, "登录状态已失效，请重新登录");
        }
        if (!"active".equals(admin.getStatus())) {
            cookieService.clearRefreshCookie(response, JwtService.SCOPE_ADMIN);
            throw BusinessException.forbidden(ErrorCode.ADMIN_ACCOUNT_DISABLED, "后台账号已被停用");
        }

        String accessToken = issueAccessAndRefresh(admin, response);
        return new TokenResponse(accessToken, TOKEN_TYPE, jwtService.accessTtlSeconds());
    }

    public void logout(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = cookieService.readRefreshCookie(request, JwtService.SCOPE_ADMIN);
        if (refreshToken != null) {
            try {
                TokenPayload payload = jwtService.parseRefreshToken(refreshToken, JwtService.SCOPE_ADMIN);
                refreshTokenStore.revoke(JwtService.SCOPE_ADMIN, payload.jti());
            } catch (RuntimeException ignored) {
                // 退出接口保持幂等。
            }
        }
        cookieService.clearRefreshCookie(response, JwtService.SCOPE_ADMIN);
    }

    private AdminUser findByAccount(String account) {
        return adminUserMapper.selectOne(new LambdaQueryWrapper<AdminUser>()
                .eq(AdminUser::getAccount, account)
                .last("LIMIT 1"));
    }

    private String issueAccessAndRefresh(AdminUser admin, HttpServletResponse response) {
        String accessToken = jwtService.createAccessToken(JwtService.SCOPE_ADMIN, admin.getId(), admin.getRole());
        IssuedToken refreshToken = jwtService.createRefreshToken(JwtService.SCOPE_ADMIN, admin.getId(), admin.getRole());
        refreshTokenStore.save(JwtService.SCOPE_ADMIN, refreshToken.jti(), admin.getId());
        cookieService.writeRefreshCookie(response, JwtService.SCOPE_ADMIN, refreshToken.token());
        return accessToken;
    }

    private AdminProfileResponse toProfile(AdminUser admin) {
        return new AdminProfileResponse(
                String.valueOf(admin.getId()),
                admin.getAccount(),
                admin.getName(),
                admin.getRole(),
                admin.getStatus(),
                TimeUtil.toOffset(admin.getLastLoginAt()),
                TimeUtil.toOffset(admin.getCreatedAt()),
                TimeUtil.toOffset(admin.getUpdatedAt()));
    }

    private String loginFailureKey(String account, String ip) {
        return "auth:login:fail:admin:" + account + ":" + ip;
    }
}