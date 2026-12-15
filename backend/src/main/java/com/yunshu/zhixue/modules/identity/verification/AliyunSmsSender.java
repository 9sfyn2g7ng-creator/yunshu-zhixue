package com.yunshu.zhixue.modules.identity.verification;

import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.dysmsapi.model.v20170525.SendSmsRequest;
import com.aliyuncs.dysmsapi.model.v20170525.SendSmsResponse;
import com.aliyuncs.profile.DefaultProfile;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 阿里云短信验证码。未配置 AccessKey / 签名 / 模板时不启用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AliyunSmsSender {

    private final AppProperties properties;
    private volatile IAcsClient client;

    public boolean isEnabled() {
        AppProperties.Auth.VerificationCode config = properties.getAuth().getVerification();
        return config.isSmsEnabled()
                && "dysms".equals(config.getSmsProvider())
                && StringUtils.hasText(config.getSmsAccessKeyId())
                && StringUtils.hasText(config.getSmsAccessKeySecret())
                && StringUtils.hasText(config.getSmsSignName())
                && StringUtils.hasText(config.getSmsTemplateCode());
    }

    public String send(String phone, String code) {
        AppProperties.Auth.VerificationCode config = properties.getAuth().getVerification();
        try {
            SendSmsRequest request = new SendSmsRequest();
            request.setPhoneNumbers(phone);
            request.setSignName(config.getSmsSignName());
            request.setTemplateCode(config.getSmsTemplateCode());
            request.setTemplateParam("{\"code\":\"" + code + "\"}");
            SendSmsResponse response = client(config).getAcsResponse(request);
            if (response == null || !"OK".equals(response.getCode())) {
                throw new IllegalStateException(response == null ? "empty response" : response.getMessage());
            }
            return code;
        } catch (Exception ex) {
            log.error("阿里云短信发送失败 phone={} reason={}",
                    maskPhone(phone), ex.getMessage());
            throw new BusinessException(ErrorCode.AUTH_CODE_SEND_FAILED,
                    HttpStatus.SERVICE_UNAVAILABLE, "验证码短信发送失败，请稍后重试");
        }
    }

    private IAcsClient client(AppProperties.Auth.VerificationCode config) {
        IAcsClient current = client;
        if (current == null) {
            synchronized (this) {
                if (client == null) {
                    DefaultProfile profile = DefaultProfile.getProfile(config.getSmsRegionId(),
                            config.getSmsAccessKeyId(), config.getSmsAccessKeySecret());
                    client = new DefaultAcsClient(profile);
                }
                current = client;
            }
        }
        return current;
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return "***";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}