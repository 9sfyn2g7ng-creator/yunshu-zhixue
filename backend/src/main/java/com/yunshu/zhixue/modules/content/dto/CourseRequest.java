package com.yunshu.zhixue.modules.content.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record CourseRequest(
        @NotNull(message = "请选择所属阶段")
        Long stageId,
        @NotBlank(message = "请输入课程名称")
        @Size(max = 200, message = "课程名称不能超过 200 字符")
        String name,
        @Size(max = 5000, message = "课程简介不能超过 5000 字符")
        String description,
        @Size(max = 500, message = "封面链接不能超过 500 字符")
        String coverUrl,
        Long coverFileId,
        @NotBlank(message = "请输入 B 站链接")
        @Size(max = 500, message = "B 站链接不能超过 500 字符")
        String bilibiliUrl,
        @Size(max = 32, message = "BV 号不能超过 32 字符")
        String bvid,
        Integer durationSeconds,
        Integer videoCount,
        @Size(max = 100, message = "UP 主不能超过 100 字符")
        String upName,
        @NotBlank(message = "请选择难度")
        String difficulty,
        JsonNode tags,
        Boolean isRequired,
        Integer sortOrder,
        OffsetDateTime updatedAt
) {
}