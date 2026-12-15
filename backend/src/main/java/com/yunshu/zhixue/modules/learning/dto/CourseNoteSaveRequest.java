package com.yunshu.zhixue.modules.learning.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CourseNoteSaveRequest(
        @NotBlank(message = "笔记内容不能为空")
        @Size(max = 5000, message = "笔记不能超过 5000 字符")
        String content,

        @Positive(message = "page 必须大于 0")
        Integer page
) {
}