package com.yunshu.zhixue.modules.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record OperationLogBatchDeleteRequest(
        @NotEmpty(message = "请选择要删除的日志")
        @Size(max = 200, message = "单次最多删除 200 条日志")
        List<@NotBlank(message = "日志 ID 不能为空") String> ids
) {
}