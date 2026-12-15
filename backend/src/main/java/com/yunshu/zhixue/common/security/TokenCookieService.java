package com.yunshu.zhixue.common.security;

import com.yunshu.zhixue.config.AppProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * refresh token 只走 httpOnly Cookie，前端 JS 不可读取。
 */
@Service
@RequiredArgsConstructor
public class TokenCookieService {

    private final AppProperties properties;

    public void writeRefreshCookie(HttpServletResponse response, String scope, String token) {
        ResponseCookie cookie = ResponseCookie
                .from(cookieName(scope), token)
                .httpOnly(true)
                .secure(properties.getAuth().isRefreshCookieSecure())
                .path(cookiePath(scope))
                .maxAge(properties.getJwt().getRefreshTtl())
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public void clearRefreshCookie(HttpServletResponse response, String scope) {
        ResponseCookie cookie = ResponseCookie
                .from(cookieName(scope), "")
                .httpOnly(true)
                .secure(properties.getAuth().isRefreshCookieSecure())
                .path(cookiePath(scope))
                .maxAge(Duration.ZERO)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public String readRefreshCookie(HttpServletRequest request, String scope) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        String name = cookieName(scope);
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private String cookieName(String scope) {
        return JwtService.SCOPE_ADMIN.equals(scope)
                ? properties.getAuth().getAdminCookieName()
                : properties.getAuth().getStudentCookieName();
    }

    private String cookiePath(String scope) {
        return JwtService.SCOPE_ADMIN.equals(scope)
                ? properties.getAuth().getAdminCookiePath()
                : properties.getAuth().getStudentCookiePath();
    }
}