package com.yunshu.zhixue.common.error;

/**
 * 稳定业务错误码。已发布的错误码不得改变语义。
 */
public final class ErrorCode {

    public static final String VALIDATION_ERROR = "VALIDATION_ERROR";
    public static final String AUTH_REQUIRED = "AUTH_REQUIRED";
    public static final String AUTH_INVALID_CREDENTIALS = "AUTH_INVALID_CREDENTIALS";
    public static final String AUTH_TOKEN_EXPIRED = "AUTH_TOKEN_EXPIRED";
    public static final String AUTH_REFRESH_INVALID = "AUTH_REFRESH_INVALID";
    public static final String AUTH_ACCOUNT_EXISTS = "AUTH_ACCOUNT_EXISTS";
    public static final String AUTH_ACCOUNT_DISABLED = "AUTH_ACCOUNT_DISABLED";
    public static final String AUTH_CODE_INVALID = "AUTH_CODE_INVALID";
    public static final String AUTH_CODE_EXPIRED = "AUTH_CODE_EXPIRED";
    public static final String AUTH_RATE_LIMITED = "AUTH_RATE_LIMITED";
    public static final String AUTH_AGREEMENT_REQUIRED = "AUTH_AGREEMENT_REQUIRED";
    public static final String AUTH_CODE_SEND_FAILED = "AUTH_CODE_SEND_FAILED";

    public static final String FORBIDDEN = "FORBIDDEN";
    public static final String ADMIN_FORBIDDEN = "ADMIN_FORBIDDEN";
    public static final String ADMIN_ACCOUNT_DISABLED = "ADMIN_ACCOUNT_DISABLED";
    public static final String NOT_FOUND = "NOT_FOUND";
    public static final String STATE_CONFLICT = "STATE_CONFLICT";

    public static final String FILE_INVALID = "FILE_INVALID";
    public static final String FILE_TOO_LARGE = "FILE_TOO_LARGE";
    public static final String FILE_UPLOAD_FAILED = "FILE_UPLOAD_FAILED";
    public static final String FILE_DOWNLOAD_FAILED = "FILE_DOWNLOAD_FAILED";

    public static final String RATE_LIMITED = "RATE_LIMITED";
    public static final String INTERNAL_ERROR = "INTERNAL_ERROR";
    public static final String SERVICE_UNAVAILABLE = "SERVICE_UNAVAILABLE";

    public static final String PRACTICE_SESSION_NOT_FOUND = "PRACTICE_SESSION_NOT_FOUND";
    public static final String PRACTICE_SESSION_EXPIRED = "PRACTICE_SESSION_EXPIRED";
    public static final String PRACTICE_ALREADY_SUBMITTED = "PRACTICE_ALREADY_SUBMITTED";
    public static final String PRACTICE_SCOPE_INVALID = "PRACTICE_SCOPE_INVALID";
    public static final String PRACTICE_QUESTION_INSUFFICIENT = "PRACTICE_QUESTION_INSUFFICIENT";
    public static final String PRACTICE_ANSWER_INVALID = "PRACTICE_ANSWER_INVALID";
    public static final String PRACTICE_QUESTION_NOT_IN_SESSION = "PRACTICE_QUESTION_NOT_IN_SESSION";
    public static final String PRACTICE_NOT_SUBMITTED = "PRACTICE_NOT_SUBMITTED";
    public static final String PRACTICE_GRADING_STATE_INVALID = "PRACTICE_GRADING_STATE_INVALID";
    public static final String PRACTICE_RATE_LIMITED = "PRACTICE_RATE_LIMITED";

    public static final String INTERVIEW_SESSION_NOT_FOUND = "INTERVIEW_SESSION_NOT_FOUND";
    public static final String INTERVIEW_SESSION_EXPIRED = "INTERVIEW_SESSION_EXPIRED";
    public static final String INTERVIEW_ALREADY_SUBMITTED = "INTERVIEW_ALREADY_SUBMITTED";
    public static final String INTERVIEW_QUESTION_NOT_IN_SESSION = "INTERVIEW_QUESTION_NOT_IN_SESSION";
    public static final String INTERVIEW_QUESTION_INSUFFICIENT = "INTERVIEW_QUESTION_INSUFFICIENT";
    public static final String INTERVIEW_ANSWER_INVALID = "INTERVIEW_ANSWER_INVALID";
    public static final String INTERVIEW_ANSWER_IMMUTABLE = "INTERVIEW_ANSWER_IMMUTABLE";
    public static final String INTERVIEW_NOT_COMPLETE = "INTERVIEW_NOT_COMPLETE";
    public static final String INTERVIEW_FOLLOW_UP_FAILED = "INTERVIEW_FOLLOW_UP_FAILED";
    public static final String INTERVIEW_FOLLOW_UP_STATE_INVALID = "INTERVIEW_FOLLOW_UP_STATE_INVALID";
    public static final String INTERVIEW_REPORT_NOT_READY = "INTERVIEW_REPORT_NOT_READY";
    public static final String INTERVIEW_REPORT_FAILED = "INTERVIEW_REPORT_FAILED";
    public static final String INTERVIEW_REPORT_GENERATING = "INTERVIEW_REPORT_GENERATING";
    public static final String INTERVIEW_REPORT_PDF_FAILED = "INTERVIEW_REPORT_PDF_FAILED";

    private ErrorCode() {
    }
}