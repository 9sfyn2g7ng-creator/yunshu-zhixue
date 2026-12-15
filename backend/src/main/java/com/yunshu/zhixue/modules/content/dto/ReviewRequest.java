package com.yunshu.zhixue.modules.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @NotBlank(message = "请选择审核结果")
        String decision,
        @Size(max = 500, message = "驳回原因不能超过 500 字符")
        String reason
) {
}