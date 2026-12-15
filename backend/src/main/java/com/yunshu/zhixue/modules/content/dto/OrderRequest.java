package com.yunshu.zhixue.modules.content.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record OrderRequest(
        @NotEmpty(message = "排序项不能为空")
        @Size(max = 100, message = "单次最多调整 100 项")
        List<@Valid OrderItem> items
) {

    public record OrderItem(
            @NotNull(message = "缺少 ID")
            Long id,
            @NotNull(message = "缺少排序值")
            Integer sortOrder
    ) {
    }
}