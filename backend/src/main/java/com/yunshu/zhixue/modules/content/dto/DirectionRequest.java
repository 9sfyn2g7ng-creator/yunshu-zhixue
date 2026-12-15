package com.yunshu.zhixue.modules.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record DirectionRequest(
        @NotBlank(message = "请输入方向名称")
        @Size(max = 100, message = "方向名称不能超过 100 字符")
        String name,
        @Size(max = 5000, message = "方向简介不能超过 5000 字符")
        String description,
        Integer sortOrder,
        OffsetDateTime updatedAt
) {
}