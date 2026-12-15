package com.yunshu.zhixue.modules.question.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QuestionParseTextRequest(
        @NotBlank(message = "请粘贴题目文本")
        @Size(max = 20000, message = "题目文本不能超过 20000 字符")
        String text
) {
}