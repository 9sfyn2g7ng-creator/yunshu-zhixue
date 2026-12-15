package com.yunshu.zhixue.modules.identity.verification;

import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.config.AppProperties;
import com.yunshu.zhixue.modules.system.service.SystemSettingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * SMTP 邮件验证码。未配置 AUTH_EMAIL_ENABLED / MAIL_HOST / AUTH_EMAIL_FROM 时不启用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmtpEmailSender {

    private final AppProperties properties;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final SystemSettingService systemSettingService;
    private final Environment environment;

    public boolean isEnabled() {
        AppProperties.Auth.VerificationCode config = properties.getAuth().getVerification();
        return config.isEmailEnabled()
                && StringUtils.hasText(config.getEmailFrom())
                && StringUtils.hasText(environment.getProperty("spring.mail.host"))
                && mailSenderProvider.getIfAvailable() != null;
    }

    public String send(String email, String code, String purpose) {
        try {
            JavaMailSender sender = mailSenderProvider.getIfAvailable();
            if (sender == null) {
                throw new IllegalStateException("JavaMailSender 未配置");
            }
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(properties.getAuth().getVerification().getEmailFrom());
            message.setTo(email);
            message.setSubject("【" + systemSettingService.platformName() + "】验证码");
            message.setText("你的验证码是：" + code + "\n"
                    + "用途：" + purposeLabel(purpose) + "\n"
                    + "验证码 10 分钟内有效，请勿泄露给他人。");
            sender.send(message);
            return code;
        } catch (Exception ex) {
            log.error("验证码邮件发送失败 reason={}", ex.getMessage());
            throw new BusinessException(ErrorCode.AUTH_CODE_SEND_FAILED,
                    HttpStatus.SERVICE_UNAVAILABLE, "验证码邮件发送失败，请稍后重试");
        }
    }

    private String purposeLabel(String purpose) {
        return switch (purpose) {
            case "register" -> "注册";
            case "login" -> "登录";
            case "reset_password" -> "找回密码";
            default -> "账号验证";
        };
    }
}