package com.yunshu.zhixue.common.security;

import com.yunshu.zhixue.config.AppProperties;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties();
        properties.getJwt().setIssuer("yunshu-zhixue");
        properties.getJwt().setStudentSecret("student-secret-for-unit-test-0123456789");
        properties.getJwt().setAdminSecret("admin-secret-for-unit-test-0123456789");
        properties.getJwt().setAccessTtl(Duration.ofHours(2));
        properties.getJwt().setRefreshTtl(Duration.ofDays(7));
        jwtService = new JwtService(properties);
        jwtService.init();
    }

    @Test
    void accessTokenRoundTrip() {
        String token = jwtService.createAccessToken(JwtService.SCOPE_STUDENT, 42L, "student");

        TokenPayload payload = jwtService.parseAccessToken(token, JwtService.SCOPE_STUDENT);

        assertEquals(42L, payload.userId());
        assertEquals(JwtService.SCOPE_STUDENT, payload.scope());
        assertEquals(JwtService.TYPE_ACCESS, payload.type());
        assertNotNull(payload.jti());
        assertEquals(7200, jwtService.accessTtlSeconds());
    }

    @Test
    void studentTokenCannotBeParsedAsAdmin() {
        String token = jwtService.createAccessToken(JwtService.SCOPE_STUDENT, 42L, "student");

        assertThrows(JwtException.class, () -> jwtService.parseAccessToken(token, JwtService.SCOPE_ADMIN));
    }

    @Test
    void refreshTokenRoundTrip() {
        IssuedToken issued = jwtService.createRefreshToken(JwtService.SCOPE_ADMIN, 7L, "super_admin");

        TokenPayload payload = jwtService.parseRefreshToken(issued.token(), JwtService.SCOPE_ADMIN);

        assertEquals(7L, payload.userId());
        assertEquals(JwtService.TYPE_REFRESH, payload.type());
        assertEquals(issued.jti(), payload.jti());
        assertEquals("super_admin", payload.role());
    }

    @Test
    void refreshTokenCannotBeUsedAsAccessToken() {
        IssuedToken issued = jwtService.createRefreshToken(JwtService.SCOPE_STUDENT, 1L, "student");

        assertThrows(JwtException.class,
                () -> jwtService.parseAccessToken(issued.token(), JwtService.SCOPE_STUDENT));
    }
}