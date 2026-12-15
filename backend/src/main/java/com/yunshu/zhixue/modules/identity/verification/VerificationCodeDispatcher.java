package com.yunshu.zhixue.modules.identity.verification;

import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * 验证码发送路由：手机走阿里云短信，邮箱走 SMTP；开发环境未配置时写日志。
 * 生产环境如果没有任何可用服务商，明确返回 503，避免“验证码已发送”但实际上没有发出。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VerificationCodeDispatcher {

    private final AliyunSmsSender smsSender;
    private final PnsSmsSender pnsSender;
    private final SmtpEmailSender emailSender;
    private final LogVerificationCodeSender logSender;
    private final Environment environment;

    /**
     * @return 实际发送的验证码（PNVS 由阿里云生成，可能与传入 code 不同）。
     */
    public String send(String accountType, String account, String code, String purpose) {
        if ("phone".equals(accountType)) {
            if (pnsSender.isEnabled()) {
                return pnsSender.send(account);
            }
            if (smsSender.isEnabled()) {
                return smsSender.send(account, code);
            }
        }
        if ("email".equals(accountType) && emailSender.isEnabled()) {
            return emailSender.send(account, code, purpose);
        }
        if (!environment.acceptsProfiles(Profiles.of("prod"))) {
            return logSender.send(accountType, account, code, purpose);
        }
        throw new BusinessException(ErrorCode.AUTH_CODE_SEND_FAILED,
                HttpStatus.SERVICE_UNAVAILABLE,
                "验证码发送服务未配置，请联系管理员");
    }
}