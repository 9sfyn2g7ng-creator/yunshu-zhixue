package com.yunshu.zhixue.modules.system;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 健康检查：/healthz 进程存活，/readyz 依赖可用性。
 */
@RestController
@RequiredArgsConstructor
public class HealthController {

    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;

    @GetMapping("/healthz")
    public Map<String, Object> healthz() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "ok");
        body.put("service", "yunshu-zhixue-api");
        body.put("time", OffsetDateTime.now(ZoneId.of("Asia/Shanghai")).toString());
        return body;
    }

    @GetMapping("/readyz")
    public ResponseEntity<Map<String, Object>> readyz() {
        Map<String, Object> checks = new LinkedHashMap<>();
        boolean databaseUp = false;
        boolean redisUp = false;

        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            databaseUp = result != null && result == 1;
        } catch (RuntimeException ex) {
            databaseUp = false;
        }

        try (RedisConnection connection = redisTemplate.getConnectionFactory().getConnection()) {
            redisUp = "PONG".equalsIgnoreCase(connection.ping());
        } catch (RuntimeException ex) {
            redisUp = false;
        }

        checks.put("database", databaseUp ? "up" : "down");
        checks.put("redis", redisUp ? "up" : "down");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", databaseUp && redisUp ? "ready" : "not_ready");
        body.put("checks", checks);
        return ResponseEntity.status(databaseUp && redisUp ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE)
                .body(body);
    }
}