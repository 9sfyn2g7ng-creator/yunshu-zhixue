package com.yunshu.zhixue.common.api;

import com.yunshu.zhixue.common.web.RequestContext;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统一成功响应：{ data, meta, request_id }。
 */
public record ApiResponse<T>(T data, Map<String, Object> meta, String requestId) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(data, Map.of(), RequestContext.requestId());
    }

    public static <T> ApiResponse<T> ok(T data, Map<String, Object> meta) {
        return new ApiResponse<>(data, meta == null ? Map.of() : meta, RequestContext.requestId());
    }

    public static <T> ApiResponse<List<T>> page(List<T> data, long total, int page, int pageSize) {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("page", page);
        meta.put("page_size", pageSize);
        meta.put("total", total);
        return new ApiResponse<>(data, meta, RequestContext.requestId());
    }
}