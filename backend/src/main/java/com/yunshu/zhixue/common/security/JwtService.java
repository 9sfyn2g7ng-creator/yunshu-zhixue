package com.yunshu.zhixue.common.security;

import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 签发与校验。学员与后台使用独立密钥、独立声明域，token 不可混用。
 */
@Service
@RequiredArgsConstructor
public class JwtService {

    public static final String SCOPE_STUDENT = "student";
    public static final String SCOPE_ADMIN = "admin";
    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";

    private final AppProperties properties;
    private SecretKey studentKey;
    private SecretKey adminKey;

    @PostConstruct
    void init() {
        String studentSecret = properties.getJwt().getStudentSecret();
        String adminSecret = properties.getJwt().getAdminSecret();
        if (studentSecret == null || studentSecret.length() < 32) {
            throw new IllegalStateException("JWT_STUDENT_SECRET 未配置或长度不足 32 字符");
        }
        if (adminSecret == null || adminSecret.length() < 32) {
            throw new IllegalStateException("JWT_ADMIN_SECRET 未配置或长度不足 32 字符");
        }
        this.studentKey = Keys.hmacShaKeyFor(studentSecret.getBytes(StandardCharsets.UTF_8));
        this.adminKey = Keys.hmacShaKeyFor(adminSecret.getBytes(StandardCharsets.UTF_8));
    }

    public String createAccessToken(String scope, Long userId, String role) {
        return buildToken(scope, userId, role, TYPE_ACCESS, UUID.randomUUID().toString(),
                Instant.now().plus(properties.getJwt().getAccessTtl()));
    }

    public IssuedToken createRefreshToken(String scope, Long userId, String role) {
        String jti = UUID.randomUUID().toString();
        Instant expiresAt = Instant.now().plus(properties.getJwt().getRefreshTtl());
        String token = buildToken(scope, userId, role, TYPE_REFRESH, jti, expiresAt);
        return new IssuedToken(token, jti, expiresAt);
    }

    public TokenPayload parseAccessToken(String token, String expectedScope) {
        return parse(token, expectedScope, TYPE_ACCESS);
    }

    public TokenPayload parseRefreshToken(String token, String expectedScope) {
        return parse(token, expectedScope, TYPE_REFRESH);
    }

    /**
     * 不预先知道 token 属于哪个域时，依次用两套密钥验签；验签失败即不可信。
     */
    public TokenPayload parseAnyAccessToken(String token) {
        try {
            return parse(token, SCOPE_STUDENT, TYPE_ACCESS);
        } catch (JwtException | IllegalArgumentException first) {
            try {
                return parse(token, SCOPE_ADMIN, TYPE_ACCESS);
            } catch (JwtException | IllegalArgumentException second) {
                throw BusinessException.unauthorized(ErrorCode.AUTH_TOKEN_EXPIRED, "登录状态已失效，请重新登录");
            }
        }
    }

    public long accessTtlSeconds() {
        return properties.getJwt().getAccessTtl().toSeconds();
    }

    private TokenPayload parse(String token, String expectedScope, String expectedType) {
        SecretKey key = SCOPE_ADMIN.equals(expectedScope) ? adminKey : studentKey;
        Jws<Claims> parsed = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(properties.getJwt().getIssuer())
                .build()
                .parseSignedClaims(token);
        Claims claims = parsed.getPayload();

        String scope = claims.get("scope", String.class);
        String type = claims.get("type", String.class);
        if (!expectedScope.equals(scope) || !expectedType.equals(type)) {
            throw new JwtException("token 作用域不匹配");
        }
        Long userId;
        try {
            userId = Long.valueOf(claims.getSubject());
        } catch (NumberFormatException ex) {
            throw new JwtException("token subject 非法", ex);
        }
        return new TokenPayload(
                userId,
                scope,
                claims.get("role", String.class),
                type,
                claims.getId(),
                claims.getIssuedAt() == null ? null : claims.getIssuedAt().toInstant(),
                claims.getExpiration() == null ? null : claims.getExpiration().toInstant());
    }

    private String buildToken(String scope, Long userId, String role, String type, String jti, Instant expiresAt) {
        SecretKey key = SCOPE_ADMIN.equals(scope) ? adminKey : studentKey;
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(properties.getJwt().getIssuer())
                .subject(String.valueOf(userId))
                .id(jti)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .claim("scope", scope)
                .claim("role", role)
                .claim("type", type)
                .signWith(key)
                .compact();
    }

    /**
     * 供异常处理统一使用的 401。
     */
    public static BusinessException unauthorized() {
        return new BusinessException(ErrorCode.AUTH_REQUIRED, HttpStatus.UNAUTHORIZED, "请先登录");
    }
}