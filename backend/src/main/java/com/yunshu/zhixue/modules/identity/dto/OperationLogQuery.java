package com.yunshu.zhixue.modules.identity.dto;

import java.time.LocalDate;

public record OperationLogQuery(
        Long adminUserId,
        String objectType,
        String objectId,
        LocalDate dateFrom,
        LocalDate dateTo,
        Boolean deleted,
        int page,
        int pageSize
) {
}