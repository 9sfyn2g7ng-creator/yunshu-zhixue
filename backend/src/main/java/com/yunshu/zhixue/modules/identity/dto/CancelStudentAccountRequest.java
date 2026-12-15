package com.yunshu.zhixue.modules.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CancelStudentAccountRequest(
        @NotBlank(message = "请输入当前密码")
        String password,
        @NotNull(message = "请确认注销账号")
        Boolean confirmation
) {
}