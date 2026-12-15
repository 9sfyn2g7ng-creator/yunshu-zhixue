package com.yunshu.zhixue.common.security;

import com.yunshu.zhixue.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * refresh token 白名单与轮换记录。Redis 只保存可重建的会话状态。
 */
@Service
@RequiredArgsConstructor
public class RefreshTokenStore {

    private static final String PREFIX = "auth:refresh:";
    private static final String REVOKE_BEFORE_PREFIX = "auth:revoke-before:";

    private final StringRedisTemplate redis;
    private final AppProperties properties;

    public void save(String scope, String jti, Long userId) {
        redis.opsForValue().set(key(scope, jti), String.valueOf(userId),
                properties.getJwt().getRefreshTtl());
    }

    /**
     * 原子取出并删除：同一 refresh token 只能使用一次，实现轮换。
     */
    public Long consume(String scope, String jti) {
        String value = redis.opsForValue().getAndDelete(key(scope, jti));
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public void revoke(String scope, String jti) {
        redis.delete(key(scope, jti));
    }

    /**
     * 吊销某用户在指定时间点之前签发的全部 refresh token（改密 / 重置密码后调用）。
     */
    public void revokeAllIssuedBeforeNow(String scope, Long userId) {
        redis.opsForValue().set(
                REVOKE_BEFORE_PREFIX + scope + ":" + userId,
                String.valueOf(Instant.now().getEpochSecond()),
                properties.getJwt().getRefreshTtl());
    }

    public boolean isIssuedBeforeRevokeCutoff(String scope, Long userId, Instant issuedAt) {
        if (issuedAt == null) {
            return true;
        }
        String value = redis.opsForValue().get(REVOKE_BEFORE_PREFIX + scope + ":" + userId);
        if (value == null) {
            return false;
        }
        try {
            return issuedAt.getEpochSecond() <= Long.parseLong(value);
        } catch (NumberFormatException ex) {
            return true;
        }
    }

    private String key(String scope, String jti) {
        return PREFIX + scope + ":" + jti;
    }
}