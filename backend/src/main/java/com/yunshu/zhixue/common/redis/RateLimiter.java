package com.yunshu.zhixue.common.redis;

import com.yunshu.zhixue.common.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * 基于 Redis 的轻量限流 / 冷却计数。Redis 丢失时允许重新尝试，不视作业务数据。
 */
@Service
@RequiredArgsConstructor
public class RateLimiter {

    private final StringRedisTemplate redis;

    public boolean exists(String key) {
        return Boolean.TRUE.equals(redis.hasKey(key));
    }

    public void set(String key, Duration ttl) {
        redis.opsForValue().set(key, "1", ttl);
    }

    public long increment(String key, Duration ttl) {
        Long value = redis.opsForValue().increment(key);
        long count = value == null ? 0 : value;
        if (count == 1) {
            redis.expire(key, ttl);
        }
        return count;
    }

    public long incrementDaily(String key, Duration ttl) {
        return increment(key, ttl);
    }

    public void clear(String key) {
        redis.delete(key);
    }

    public long ttlSeconds(String key) {
        Long ttl = redis.getExpire(key, TimeUnit.SECONDS);
        return ttl == null || ttl < 0 ? 0 : ttl;
    }

    /**
     * 达到上限时抛出 429，并返回 Retry-After。
     */
    public void assertBelow(String key, long limit, String code, String message) {
        String raw = redis.opsForValue().get(key);
        long current = 0;
        if (raw != null) {
            try {
                current = Long.parseLong(raw);
            } catch (NumberFormatException ignored) {
                current = 0;
            }
        }
        if (current >= limit) {
            long ttl = ttlSeconds(key);
            throw BusinessException.tooManyRequests(code, message, ttl > 0 ? ttl : 60);
        }
    }

    public void assertCooldown(String key, String code, String message) {
        if (exists(key)) {
            long ttl = ttlSeconds(key);
            throw BusinessException.tooManyRequests(code, message, ttl > 0 ? ttl : 60);
        }
    }
}