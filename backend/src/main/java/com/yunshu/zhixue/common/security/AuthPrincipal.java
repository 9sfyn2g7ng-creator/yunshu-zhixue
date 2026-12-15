package com.yunshu.zhixue.common.security;

/**
 * 已认证用户的轻量身份信息，由 JWT 过滤器写入 SecurityContext。
 */
public record AuthPrincipal(Long id, String scope, String role, String nickname) {

    public boolean isAdmin() {
        return JwtService.SCOPE_ADMIN.equals(scope);
    }
}