package com.yunshu.zhixue.common.api;

public record ApiErrorResponse(ApiError error, String requestId) {
}