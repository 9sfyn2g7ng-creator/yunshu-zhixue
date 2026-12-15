package com.yunshu.zhixue.modules.platform.imports.dto;

import com.fasterxml.jackson.databind.JsonNode;

public record ImportErrorRowResponse(
        int rowNo,
        JsonNode errors,
        JsonNode rawData
) {
}