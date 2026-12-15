package com.yunshu.zhixue.modules.identity.service;

import com.yunshu.zhixue.common.api.ErrorDetail;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.modules.identity.entity.Student;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 账号格式与账号类型判定。
 */
public final class AccountSupport {

    private static final Pattern PHONE = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int EMAIL_MAX_LENGTH = 254;

    private AccountSupport() {
    }

    public static String normalize(String accountType, String account) {
        if (account == null) {
            throw invalid("account", "账号不能为空");
        }
        String trimmed = account.trim();
        if ("phone".equals(accountType)) {
            if (!PHONE.matcher(trimmed).matches()) {
                throw invalid("account", "请输入中国大陆 11 位手机号");
            }
            return trimmed;
        }
        if ("email".equals(accountType)) {
            if (trimmed.length() > EMAIL_MAX_LENGTH || !EMAIL.matcher(trimmed).matches()) {
                throw invalid("account", "邮箱格式不正确");
            }
            return trimmed.toLowerCase(Locale.ROOT);
        }
        throw invalid("account_type", "账号类型只能是 phone 或 email");
    }

    public static String accountTypeOf(Student student) {
        return student.getPhoneHash() != null ? "phone" : "email";
    }

    public static String ciphertextAccount(Student student, com.yunshu.zhixue.common.crypto.ContactCryptoService crypto) {
        return "phone".equals(accountTypeOf(student))
                ? crypto.decrypt(student.getPhoneEnc())
                : crypto.decrypt(student.getEmailEnc());
    }

    private static BusinessException invalid(String field, String message) {
        return new BusinessException(ErrorCode.VALIDATION_ERROR, org.springframework.http.HttpStatus.BAD_REQUEST,
                message, List.of(new ErrorDetail(field, message)));
    }
}