package com.yunshu.zhixue.common.error;

import com.yunshu.zhixue.common.api.ErrorDetail;
import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.List;

@Getter
public class BusinessException extends RuntimeException {

    private final String code;
    private final HttpStatus status;
    private final List<ErrorDetail> details;
    private final Long retryAfterSeconds;

    public BusinessException(String code, HttpStatus status, String message) {
        this(code, status, message, List.of(), null);
    }

    public BusinessException(String code, HttpStatus status, String message, List<ErrorDetail> details) {
        this(code, status, message, details, null);
    }

    public BusinessException(String code, HttpStatus status, String message,
                             List<ErrorDetail> details, Long retryAfterSeconds) {
        super(message);
        this.code = code;
        this.status = status;
        this.details = details == null ? List.of() : details;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public static BusinessException badRequest(String code, String message) {
        return new BusinessException(code, HttpStatus.BAD_REQUEST, message);
    }

    public static BusinessException unauthorized(String code, String message) {
        return new BusinessException(code, HttpStatus.UNAUTHORIZED, message);
    }

    public static BusinessException forbidden(String code, String message) {
        return new BusinessException(code, HttpStatus.FORBIDDEN, message);
    }

    public static BusinessException notFound(String code, String message) {
        return new BusinessException(code, HttpStatus.NOT_FOUND, message);
    }

    public static BusinessException conflict(String code, String message) {
        return new BusinessException(code, HttpStatus.CONFLICT, message);
    }

    public static BusinessException unprocessable(String code, String message) {
        return new BusinessException(code, HttpStatus.UNPROCESSABLE_ENTITY, message);
    }

    public static BusinessException tooManyRequests(String code, String message, long retryAfterSeconds) {
        return new BusinessException(code, HttpStatus.TOO_MANY_REQUESTS, message, List.of(), retryAfterSeconds);
    }

    public static BusinessException unavailable(String code, String message) {
        return new BusinessException(code, HttpStatus.SERVICE_UNAVAILABLE, message);
    }
}