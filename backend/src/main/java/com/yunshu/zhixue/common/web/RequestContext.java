package com.yunshu.zhixue.common.web;

import org.slf4j.MDC;

/**
 * 当前请求的追踪信息。request_id 由 RequestIdFilter 写入 MDC。
 */
public final class RequestContext {

    public static final String REQUEST_ID = "request_id";
    public static final String HEADER = "X-Request-Id";

    private RequestContext() {
    }

    public static String requestId() {
        String value = MDC.get(REQUEST_ID);
        return value == null || value.isBlank() ? "req_unknown" : value;
    }
}