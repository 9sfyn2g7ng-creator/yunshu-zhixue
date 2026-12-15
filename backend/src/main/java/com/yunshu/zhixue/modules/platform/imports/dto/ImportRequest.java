package com.yunshu.zhixue.modules.platform.imports.dto;

import jakarta.validation.constraints.NotNull;

public record ImportRequest(
        @NotNull(message = "请先上传导入文件")
        Long fileId
) {
}