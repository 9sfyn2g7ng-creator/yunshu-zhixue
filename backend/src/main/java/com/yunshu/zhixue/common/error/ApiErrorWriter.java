package com.yunshu.zhixue.common.error;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.api.ApiError;
import com.yunshu.zhixue.common.api.ApiErrorResponse;
import com.yunshu.zhixue.common.api.ErrorDetail;
import com.yunshu.zhixue.common.web.RequestContext;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 供 Servlet Filter 等无法使用 @RestControllerAdvice 的场景写出统一错误响应。
 */
@Component
@RequiredArgsConstructor
public class ApiErrorWriter {

    private final ObjectMapper objectMapper;

    public void write(HttpServletResponse response, int status, String code, String message) throws IOException {
        write(response, status, code, message, List.of());
    }

    public void write(HttpServletResponse response, int status, String code,
                      String message, List<ErrorDetail> details) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiErrorResponse body = new ApiErrorResponse(
                new ApiError(code, message, details == null ? List.of() : details),
                RequestContext.requestId());
        objectMapper.writeValue(response.getWriter(), body);
    }
}