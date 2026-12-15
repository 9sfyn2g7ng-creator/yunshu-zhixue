package com.yunshu.zhixue.common.time;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * 服务端统一使用 Asia/Shanghai；对外时间以 ISO 8601 带时区返回。
 */
public final class TimeUtil {

    public static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private TimeUtil() {
    }

    public static OffsetDateTime toOffset(LocalDateTime value) {
        return value == null ? null : value.atZone(SHANGHAI).toOffsetDateTime();
    }

    public static String todayKey() {
        return LocalDate.now(SHANGHAI).format(DAY_FORMAT);
    }
}