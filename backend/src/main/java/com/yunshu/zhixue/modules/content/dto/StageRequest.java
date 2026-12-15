package com.yunshu.zhixue.modules.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record StageRequest(
        @NotNull(message = "请选择所属方向")
        Long directionId,
        @NotBlank(message = "请输入阶段名称")
        @Size(max = 100, message = "阶段名称不能超过 100 字符")
        String name,
        @Size(max = 5000, message = "阶段简介不能超过 5000 字符")
        String description,
        Integer sortOrder,
        OffsetDateTime updatedAt
) {
}