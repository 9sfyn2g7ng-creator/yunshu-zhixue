package com.yunshu.zhixue.modules.identity.verification;

import com.yunshu.zhixue.common.crypto.ContactCryptoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 开发/测试环境的验证码输出：只写日志，不真正发短信或邮件。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LogVerificationCodeSender {

    private final ContactCryptoService crypto;

    public String send(String accountType, String account, String code, String purpose) {
        log.warn("DEV ONLY: verification code for {} ({}) purpose={} is {}",
                crypto.mask(accountType, account), accountType, purpose, code);
        return code;
    }
}