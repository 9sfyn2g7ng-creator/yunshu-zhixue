package com.yunshu.zhixue.modules.identity.verification;

import com.aliyuncs.CommonRequest;
import com.aliyuncs.CommonResponse;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.http.MethodType;
import com.aliyuncs.profile.DefaultProfile;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 阿里云号码认证服务（PNVS）短信认证：SendSmsVerifyCode。
 *
 * <p>使用平台赠送/默认签名模板时无需自行申请短信签名；验证码由阿里云生成并在响应中返回。
 * 适用于没有企业签名资质的个人开发者。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PnsSmsSender {

    public static final String SENTINEL = "PNS";
    private static final String DEFAULT_TEMPLATE_PARAM = "{\"code\":\"##code##\",\"min\":\"5\"}";

    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private volatile IAcsClient client;

    public boolean isEnabled() {
        AppProperties.Auth.VerificationCode config = properties.getAuth().getVerification();
        return config.isSmsEnabled()
                && "pns".equals(config.getSmsProvider())
                && StringUtils.hasText(config.getPnsEndpoint())
                && StringUtils.hasText(config.getPnsSignName())
                && StringUtils.hasText(config.getPnsTemplateCode());
    }

    /**
     * @return 阿里云实际下发的验证码，用于本服务校验。
     */
    public String send(String phone) {
        AppProperties.Auth.VerificationCode config = properties.getAuth().getVerification();
        try {
            CommonRequest request = new CommonRequest();
            request.setSysMethod(MethodType.POST);
            request.setSysDomain(config.getPnsEndpoint());
            request.setSysVersion("2017-05-25");
            request.setSysAction("SendSmsVerifyCode");
            request.putQueryParameter("PhoneNumber", phone);
            request.putQueryParameter("CountryCode", "86");
            request.putQueryParameter("SignName", config.getPnsSignName());
            request.putQueryParameter("TemplateCode", config.getPnsTemplateCode());
            request.putQueryParameter("TemplateParam", StringUtils.hasText(config.getPnsTemplateParam())
                    ? config.getPnsTemplateParam() : DEFAULT_TEMPLATE_PARAM);
            request.putQueryParameter("CodeLength", "6");
            request.putQueryParameter("ValidTime", "300");
            if (StringUtils.hasText(config.getPnsSchemeName())) {
                request.putQueryParameter("SchemeName", config.getPnsSchemeName());
            }

            CommonResponse response = client(config).getCommonResponse(request);
            if (response == null || !StringUtils.hasText(response.getData())) {
                throw new IllegalStateException("empty response");
            }
            JsonNode root = objectMapper.readTree(response.getData());
            boolean success = root.path("Success").asBoolean(false);
            String code = root.path("Code").asText("");
            if (!success && !"OK".equalsIgnoreCase(code)) {
                throw new IllegalStateException(code + ": " + root.path("Message").asText(""));
            }
            // PNVS 生成并下发验证码，不在响应中返回；后续用 CheckSmsVerifyCode 校验。
            log.info("号码认证短信已发送 phone={}", maskPhone(phone));
            return SENTINEL;
        } catch (Exception ex) {
            log.error("号码认证短信发送失败 phone={} reason={}", maskPhone(phone), ex.getMessage());
            throw new BusinessException(ErrorCode.AUTH_CODE_SEND_FAILED,
                    HttpStatus.SERVICE_UNAVAILABLE, "验证码短信发送失败，请稍后重试");
        }
    }

    /**
     * 校验 PNVS 下发的验证码。
     */
    public boolean verify(String phone, String code) {
        AppProperties.Auth.VerificationCode config = properties.getAuth().getVerification();
        try {
            CommonRequest request = new CommonRequest();
            request.setSysMethod(MethodType.POST);
            request.setSysDomain(config.getPnsEndpoint());
            request.setSysVersion("2017-05-25");
            request.setSysAction("CheckSmsVerifyCode");
            request.putQueryParameter("PhoneNumber", phone);
            request.putQueryParameter("CountryCode", "86");
            request.putQueryParameter("VerifyCode", code);
            if (StringUtils.hasText(config.getPnsSchemeName())) {
                request.putQueryParameter("SchemeName", config.getPnsSchemeName());
            }
            CommonResponse response = client(config).getCommonResponse(request);
            if (response == null || !StringUtils.hasText(response.getData())) {
                return false;
            }
            JsonNode root = objectMapper.readTree(response.getData());
            boolean success = root.path("Success").asBoolean(false);
            String resultCode = root.path("Code").asText("");
            if (!success || !"OK".equalsIgnoreCase(resultCode)) {
                log.warn("PNVS 验证码校验失败 phone={} code={} message={}",
                        maskPhone(phone), resultCode, root.path("Message").asText(""));
                return false;
            }
            String result = root.path("Model").path("VerifyResult").asText("");
            if (StringUtils.hasText(result)) {
                return "PASS".equalsIgnoreCase(result) || "true".equalsIgnoreCase(result);
            }
            return true;
        } catch (Exception ex) {
            log.error("PNVS 验证码校验异常 phone={} reason={}", maskPhone(phone), ex.getMessage());
            return false;
        }
    }

    private IAcsClient client(AppProperties.Auth.VerificationCode config) {
        IAcsClient current = client;
        if (current == null) {
            synchronized (this) {
                if (client == null) {
                    DefaultProfile profile = DefaultProfile.getProfile(
                            StringUtils.hasText(config.getSmsRegionId())
                                    ? config.getSmsRegionId() : "cn-hangzhou",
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