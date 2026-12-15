package com.yunshu.zhixue.modules.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BilibiliPreviewRequest(
        @NotBlank(message = "请输入 B 站链接")
        @Size(max = 500, message = "B 站链接不能超过 500 字符")
        String url
) {
}