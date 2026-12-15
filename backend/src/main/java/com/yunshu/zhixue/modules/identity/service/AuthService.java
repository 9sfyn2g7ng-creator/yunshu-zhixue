package com.yunshu.zhixue.modules.identity.service;

import com.yunshu.zhixue.common.crypto.ContactCryptoService;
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
import com.yunshu.zhixue.modules.identity.dto.LoginRequest;
import com.yunshu.zhixue.modules.identity.dto.PasswordResetRequest;
import com.yunshu.zhixue.modules.identity.dto.RegisterRequest;
import com.yunshu.zhixue.modules.identity.dto.StudentProfileResponse;
import com.yunshu.zhixue.modules.identity.dto.StudentSessionResponse;
import com.yunshu.zhixue.modules.identity.dto.TokenResponse;
import com.yunshu.zhixue.modules.identity.dto.VerificationCodeRequest;
import com.yunshu.zhixue.modules.identity.dto.VerificationCodeResponse;
import com.yunshu.zhixue.modules.identity.entity.Student;
import com.yunshu.zhixue.modules.identity.entity.StudentLoginLog;
import com.yunshu.zhixue.modules.identity.mapper.StudentLoginLogMapper;
import com.yunshu.zhixue.modules.identity.mapper.StudentMapper;
import com.yunshu.zhixue.modules.system.service.SystemSettingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 学员认证用例编排：验证码、注册、登录、刷新、退出、重置密码。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String TOKEN_TYPE = "bearer";

    private final StudentMapper studentMapper;
    private final StudentLoginLogMapper loginLogMapper;
    private final StudentAccountService accountService;
    private final VerificationCodeService verificationCodeService;
    private final ContactCryptoService crypto;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenStore refreshTokenStore;
    private final TokenCookieService cookieService;
    private final RateLimiter rateLimiter;
    private final SystemSettingService systemSettingService;

    public VerificationCodeResponse sendVerificationCode(VerificationCodeRequest request) {
        VerificationCodeService.SendResult result = verificationCodeService.send(
                request.accountType(), request.account(), request.purpose());
        return new VerificationCodeResponse(result.expiresIn(), result.retryAfter());
    }

    @Transactional
    public StudentSessionResponse register(RegisterRequest request, HttpServletRequest httpRequest,
                                           HttpServletResponse httpResponse) {
        if (!Boolean.TRUE.equals(request.agreement())) {
            throw BusinessException.unprocessable(ErrorCode.AUTH_AGREEMENT_REQUIRED, "请先阅读并同意用户协议");
        }
        String account = AccountSupport.normalize(request.accountType(), request.account());
        verificationCodeService.verify(request.accountType(), account, "register", request.verificationCode());

        if (accountService.findByAccount(request.accountType(), account) != null) {
            throw BusinessException.conflict(ErrorCode.AUTH_ACCOUNT_EXISTS, "该账号已注册，请直接登录");
        }

        String accountHash = crypto.hmac(account);
        Student student = new Student();
        if ("phone".equals(request.accountType())) {
            student.setPhoneEnc(crypto.encrypt(account));
            student.setPhoneHash(accountHash);
        } else {
            student.setEmailEnc(crypto.encrypt(account));
            student.setEmailHash(accountHash);
        }
        student.setPasswordHash(passwordEncoder.encode(request.password()));
        student.setNickname(resolveNickname(request, account));
        student.setStatus("active");

        try {
            studentMapper.insert(student);
        } catch (DuplicateKeyException ex) {
            throw BusinessException.conflict(ErrorCode.AUTH_ACCOUNT_EXISTS, "该账号已注册，请直接登录");
        }

        // 重新读取，拿到数据库默认生成的 created_at 等字段。
        Student saved = studentMapper.selectById(student.getId());
        recordLogin(saved.getId(), "password", httpRequest);
        return issueStudentSession(saved, httpResponse);
    }

    @Transactional
    public StudentSessionResponse login(LoginRequest request, HttpServletRequest httpRequest,
                                        HttpServletResponse httpResponse) {
        String account = AccountSupport.normalize(request.accountType(), request.account());
        String failureKey = loginFailureKey(request.accountType(), account, RequestUtil.clientIp(httpRequest));
        int loginFailLimit = systemSettingService.loginFailLimit();
        Duration loginFailWindow = Duration.ofMinutes(systemSettingService.loginFailWindowMinutes());
        rateLimiter.assertBelow(failureKey, loginFailLimit, ErrorCode.AUTH_RATE_LIMITED,
                "登录失败次数过多，请稍后再试");

        Student student = accountService.findByAccount(request.accountType(), account);

        if ("password".equals(request.loginType())) {
            if (request.password() == null || request.password().isBlank()) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "请输入密码");
            }
            if (student == null || !passwordEncoder.matches(request.password(), student.getPasswordHash())) {
                recordLoginFailure(failureKey, loginFailWindow);
                throw invalidCredentials();
            }
        } else {
            if (request.verificationCode() == null || request.verificationCode().isBlank()) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "请输入验证码");
            }
            verificationCodeService.verify(request.accountType(), account, "login", request.verificationCode());
            if (student == null) {
                recordLoginFailure(failureKey, loginFailWindow);
                throw invalidCredentials();
            }
        }

        if (!"active".equals(student.getStatus())) {
            throw BusinessException.forbidden(ErrorCode.AUTH_ACCOUNT_DISABLED, "账号已被禁用或注销");
        }

        rateLimiter.clear(failureKey);
        Student loginPatch = new Student();
        loginPatch.setId(student.getId());
        loginPatch.setLastLoginAt(LocalDateTime.now(TimeUtil.SHANGHAI));
        studentMapper.updateById(loginPatch);
        student.setLastLoginAt(loginPatch.getLastLoginAt());
        recordLogin(student.getId(), request.loginType(), httpRequest);
        return issueStudentSession(student, httpResponse);
    }

    public TokenResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = cookieService.readRefreshCookie(request, JwtService.SCOPE_STUDENT);
        if (refreshToken == null) {
            throw BusinessException.unauthorized(ErrorCode.AUTH_REFRESH_INVALID, "登录状态已失效，请重新登录");
        }

        TokenPayload payload;
        try {
            payload = jwtService.parseRefreshToken(refreshToken, JwtService.SCOPE_STUDENT);
        } catch (RuntimeException ex) {
            cookieService.clearRefreshCookie(response, JwtService.SCOPE_STUDENT);
            throw BusinessException.unauthorized(ErrorCode.AUTH_REFRESH_INVALID, "登录状态已失效，请重新登录");
        }

        if (refreshTokenStore.isIssuedBeforeRevokeCutoff(
                JwtService.SCOPE_STUDENT, payload.userId(), payload.issuedAt())) {
            cookieService.clearRefreshCookie(response, JwtService.SCOPE_STUDENT);
            throw BusinessException.unauthorized(ErrorCode.AUTH_REFRESH_INVALID, "登录状态已失效，请重新登录");
        }

        Long userId = refreshTokenStore.consume(JwtService.SCOPE_STUDENT, payload.jti());
        if (userId == null) {
            cookieService.clearRefreshCookie(response, JwtService.SCOPE_STUDENT);
            throw BusinessException.unauthorized(ErrorCode.AUTH_REFRESH_INVALID, "登录状态已失效，请重新登录");
        }

        Student student = studentMapper.selectById(userId);
        if (student == null) {
            cookieService.clearRefreshCookie(response, JwtService.SCOPE_STUDENT);
            throw BusinessException.unauthorized(ErrorCode.AUTH_REFRESH_INVALID, "登录状态已失效，请重新登录");
        }
        if (!"active".equals(student.getStatus())) {
            cookieService.clearRefreshCookie(response, JwtService.SCOPE_STUDENT);
            throw BusinessException.forbidden(ErrorCode.AUTH_ACCOUNT_DISABLED, "账号已被禁用或注销");
        }

        String accessToken = issueAccessAndRefresh(JwtService.SCOPE_STUDENT, student.getId(),
                JwtService.SCOPE_STUDENT, response);
        return new TokenResponse(accessToken, TOKEN_TYPE, jwtService.accessTtlSeconds());
    }

    public void logout(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = cookieService.readRefreshCookie(request, JwtService.SCOPE_STUDENT);
        if (refreshToken != null) {
            try {
                TokenPayload payload = jwtService.parseRefreshToken(refreshToken, JwtService.SCOPE_STUDENT);
                refreshTokenStore.revoke(JwtService.SCOPE_STUDENT, payload.jti());
            } catch (RuntimeException ignored) {
                // 退出接口本身保持幂等：token 已失效也返回成功。
            }
        }
        cookieService.clearRefreshCookie(response, JwtService.SCOPE_STUDENT);
    }

    @Transactional
    public void resetPassword(PasswordResetRequest request) {
        String account = AccountSupport.normalize(request.accountType(), request.account());
        verificationCodeService.verify(request.accountType(), account, "reset_password", request.verificationCode());

        Student student = accountService.findByAccount(request.accountType(), account);
        if (student == null) {
            // 不暴露账号是否存在。
            return;
        }
        Student passwordPatch = new Student();
        passwordPatch.setId(student.getId());
        passwordPatch.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        studentMapper.updateById(passwordPatch);
        refreshTokenStore.revokeAllIssuedBeforeNow(JwtService.SCOPE_STUDENT, student.getId());
    }

    public StudentProfileResponse me(Long studentId) {
        return accountService.getProfile(studentId);
    }

    private StudentSessionResponse issueStudentSession(Student student, HttpServletResponse response) {
        String accessToken = issueAccessAndRefresh(JwtService.SCOPE_STUDENT, student.getId(),
                JwtService.SCOPE_STUDENT, response);
        return new StudentSessionResponse(accessToken, TOKEN_TYPE, jwtService.accessTtlSeconds(),
                accountService.toProfile(student));
    }

    private String issueAccessAndRefresh(String scope, Long userId, String role, HttpServletResponse response) {
        String accessToken = jwtService.createAccessToken(scope, userId, role);
        IssuedToken refreshToken = jwtService.createRefreshToken(scope, userId, role);
        refreshTokenStore.save(scope, refreshToken.jti(), userId);
        cookieService.writeRefreshCookie(response, scope, refreshToken.token());
        return accessToken;
    }

    private void recordLogin(Long studentId, String loginType, HttpServletRequest request) {
        StudentLoginLog loginLog = new StudentLoginLog();
        loginLog.setStudentId(studentId);
        loginLog.setLoginType(loginType);
        loginLog.setLoginAt(LocalDateTime.now(TimeUtil.SHANGHAI));
        loginLog.setIp(RequestUtil.clientIp(request));
        loginLog.setUserAgent(RequestUtil.userAgent(request));
        loginLogMapper.insert(loginLog);
    }

    private void recordLoginFailure(String failureKey, Duration window) {
        rateLimiter.increment(failureKey, window);
    }

    private BusinessException invalidCredentials() {
        return BusinessException.unauthorized(ErrorCode.AUTH_INVALID_CREDENTIALS, "账号或凭证不正确");
    }

    private String loginFailureKey(String accountType, String account, String ip) {
        return "auth:login:fail:student:" + accountType + ":" + crypto.hmac(account) + ":" + ip;
    }

    private String resolveNickname(RegisterRequest request, String account) {
        if (request.nickname() != null && !request.nickname().trim().isEmpty()) {
            return request.nickname().trim();
        }
        if ("phone".equals(request.accountType())) {
            return "学员" + account.substring(account.length() - 4);
        }
        String local = account.contains("@") ? account.substring(0, account.indexOf('@')) : account;
        return local.length() > 20 ? local.substring(0, 20) : local;
    }
}