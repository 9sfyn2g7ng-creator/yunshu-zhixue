package com.yunshu.zhixue.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.identity.service.AuditLogService;
import com.yunshu.zhixue.modules.system.dto.PublicSystemSettingsResponse;
import com.yunshu.zhixue.modules.system.dto.SystemSettingsResponse;
import com.yunshu.zhixue.modules.system.dto.SystemSettingsUpdateRequest;
import com.yunshu.zhixue.modules.system.entity.SystemSetting;
import com.yunshu.zhixue.modules.system.mapper.SystemSettingMapper;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 系统设置：只保存白名单配置，修改后写审计日志。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SystemSettingService {

    public static final String KEY_PLATFORM_NAME = "platform_name";
    private static final String KEY_VERIFICATION_CODE_TTL = "verification_code_ttl_seconds";
    private static final String KEY_VERIFICATION_CODE_RESEND = "verification_code_resend_seconds";
    private static final String KEY_VERIFICATION_CODE_DAILY_LIMIT = "verification_code_daily_limit";
    private static final String KEY_LOGIN_FAIL_LIMIT = "login_fail_limit";
    private static final String KEY_LOGIN_FAIL_WINDOW = "login_fail_window_minutes";

    private static final String DEFAULT_PLATFORM_NAME = "云枢智学";
    private static final int DEFAULT_CODE_TTL_SECONDS = 300;
    private static final int DEFAULT_CODE_RESEND_SECONDS = 60;
    private static final int DEFAULT_CODE_DAILY_LIMIT = 10;
    private static final int DEFAULT_LOGIN_FAIL_LIMIT = 10;
    private static final int DEFAULT_LOGIN_FAIL_WINDOW_MINUTES = 5;

    private final SystemSettingMapper systemSettingMapper;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    private volatile Map<String, String> cache = Map.of();

    @PostConstruct
    void init() {
        refreshCache();
    }

    public SystemSettingsResponse settings() {
        return new SystemSettingsResponse(
                platformName(),
                verificationCodeTtlSeconds(),
                verificationCodeResendSeconds(),
                verificationCodeDailyLimit(),
                loginFailLimit(),
                loginFailWindowMinutes(),
                "Asia/Shanghai",
                "S3 兼容（开发 SeaweedFS）",
                6,
                64,
                180);
    }

    public PublicSystemSettingsResponse publicSettings() {
        return new PublicSystemSettingsResponse(platformName());
    }

    @Transactional
    public SystemSettingsResponse update(SystemSettingsUpdateRequest request, AuthPrincipal principal,
                                         HttpServletRequest httpRequest) {
        Map<String, String> newValues = new LinkedHashMap<>();
        newValues.put(KEY_PLATFORM_NAME, request.platformName().trim());
        newValues.put(KEY_VERIFICATION_CODE_TTL, String.valueOf(request.verificationCodeTtlSeconds()));
        newValues.put(KEY_VERIFICATION_CODE_RESEND, String.valueOf(request.verificationCodeResendSeconds()));
        newValues.put(KEY_VERIFICATION_CODE_DAILY_LIMIT, String.valueOf(request.verificationCodeDailyLimit()));
        newValues.put(KEY_LOGIN_FAIL_LIMIT, String.valueOf(request.loginFailLimit()));
        newValues.put(KEY_LOGIN_FAIL_WINDOW, String.valueOf(request.loginFailWindowMinutes()));

        List<SystemSetting> rows = systemSettingMapper.selectList(new LambdaQueryWrapper<SystemSetting>()
                .in(SystemSetting::getSettingKey, newValues.keySet()));
        Map<String, SystemSetting> rowMap = rows.stream()
                .collect(Collectors.toMap(SystemSetting::getSettingKey, Function.identity()));

        Map<String, Map<String, String>> changes = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : newValues.entrySet()) {
            SystemSetting row = rowMap.get(entry.getKey());
            String oldValue = row == null ? null : row.getSettingValue();
            if (entry.getValue().equals(oldValue)) {
                continue;
            }
            Map<String, String> change = new LinkedHashMap<>();
            change.put("from", oldValue == null ? "" : oldValue);
            change.put("to", entry.getValue());
            changes.put(entry.getKey(), change);

            if (row == null) {
                SystemSetting created = new SystemSetting();
                created.setSettingKey(entry.getKey());
                created.setSettingValue(entry.getValue());
                created.setUpdatedBy(principal.id());
                systemSettingMapper.insert(created);
            } else {
                SystemSetting patch = new SystemSetting();
                patch.setId(row.getId());
                patch.setSettingValue(entry.getValue());
                patch.setUpdatedBy(principal.id());
                systemSettingMapper.updateById(patch);
            }
        }

        if (!changes.isEmpty()) {
            refreshCache();
            String detailJson = null;
            try {
                detailJson = objectMapper.writeValueAsString(Map.of("changes", changes));
            } catch (JsonProcessingException ex) {
                log.warn("Failed to serialize system setting update detail");
            }
            auditLogService.record(principal.id(), "update_settings", "system_setting", null,
                    detailJson, httpRequest);
        }
        return settings();
    }

    public String platformName() {
        return getString(KEY_PLATFORM_NAME, DEFAULT_PLATFORM_NAME);
    }

    public int verificationCodeTtlSeconds() {
        return getInt(KEY_VERIFICATION_CODE_TTL, DEFAULT_CODE_TTL_SECONDS, 60, 900);
    }

    public int verificationCodeResendSeconds() {
        return getInt(KEY_VERIFICATION_CODE_RESEND, DEFAULT_CODE_RESEND_SECONDS, 30, 600);
    }

    public int verificationCodeDailyLimit() {
        return getInt(KEY_VERIFICATION_CODE_DAILY_LIMIT, DEFAULT_CODE_DAILY_LIMIT, 1, 100);
    }

    public int loginFailLimit() {
        return getInt(KEY_LOGIN_FAIL_LIMIT, DEFAULT_LOGIN_FAIL_LIMIT, 1, 100);
    }

    public int loginFailWindowMinutes() {
        return getInt(KEY_LOGIN_FAIL_WINDOW, DEFAULT_LOGIN_FAIL_WINDOW_MINUTES, 1, 60);
    }

    private void refreshCache() {
        try {
            List<SystemSetting> rows = systemSettingMapper.selectList(null);
            Map<String, String> loaded = rows.stream()
                    .collect(Collectors.toMap(SystemSetting::getSettingKey, SystemSetting::getSettingValue,
                            (left, right) -> left));
            this.cache = Map.copyOf(loaded);
        } catch (RuntimeException ex) {
            log.warn("Failed to load system settings, keep current cache", ex);
        }
    }

    private String getString(String key, String defaultValue) {
        String value = cache.get(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private int getInt(String key, int defaultValue, int min, int max) {
        String raw = cache.get(key);
        if (raw == null) {
            return defaultValue;
        }
        try {
            int value = Integer.parseInt(raw);
            return value < min || value > max ? defaultValue : value;
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }
}