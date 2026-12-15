package com.yunshu.zhixue.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

/**
 * 应用级配置。敏感项只允许通过环境变量注入。
 */
@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Cors cors = new Cors();
    private Jwt jwt = new Jwt();
    private Auth auth = new Auth();
    private Crypto crypto = new Crypto();
    private Storage storage = new Storage();
    private Seed seed = new Seed();
    private Ai ai = new Ai();
    private Pdf pdf = new Pdf();

    @Data
    public static class Cors {
        /** 逗号分隔的允许来源。 */
        private String allowedOrigins =
                "http://localhost:5173,http://127.0.0.1:5173,http://localhost:5174,http://127.0.0.1:5174";

        public List<String> origins() {
            return Arrays.stream(allowedOrigins.split(","))
                    .map(String::trim)
                    .filter(value -> !value.isEmpty())
                    .toList();
        }
    }

    @Data
    public static class Jwt {
        private String issuer = "yunshu-zhixue";
        private String studentSecret;
        private String adminSecret;
        private Duration accessTtl = Duration.ofHours(2);
        private Duration refreshTtl = Duration.ofDays(7);
    }

    @Data
    public static class Auth {
        private boolean refreshCookieSecure = false;
        private String studentCookieName = "ys_student_refresh";
        private String adminCookieName = "ys_admin_refresh";
        private String studentCookiePath = "/api/v1/auth";
        private String adminCookiePath = "/api/v1/admin/auth";
        /** 仅开发环境使用：固定验证码。生产必须为空。 */
        private String devFixedCode = "";
        private VerificationCode verification = new VerificationCode();

        @Data
        public static class VerificationCode {
            private boolean smsEnabled = false;
            /** dysms（普通短信）或 pns（号码认证服务短信认证） */
            private String smsProvider = "dysms";
            private String smsAccessKeyId;
            private String smsAccessKeySecret;
            private String smsSignName;
            private String smsTemplateCode;
            private String smsRegionId = "cn-hangzhou";
            private String pnsEndpoint = "dypnsapi.aliyuncs.com";
            private String pnsSchemeName;
            private String pnsSignName;
            private String pnsTemplateCode;
            private String pnsTemplateParam = "{\"code\":\"##code##\",\"min\":\"5\"}";
            private boolean emailEnabled = false;
            private String emailFrom;
        }
    }

    @Data
    public static class Crypto {
        /** 32 字节 AES-256 密钥的 base64。 */
        private String aesKey;
        private String hmacKey;
    }

    @Data
    public static class Storage {
        private String endpoint = "http://127.0.0.1:8333";
        private String accessKey;
        private String secretKey;
        private String bucket = "yunshu-zhixue";
        private String region = "us-east-1";
        private Duration presignTtl = Duration.ofMinutes(10);
    }

    @Data
    public static class Seed {
        private boolean enabled = false;
        private String adminAccount = "admin";
        private String adminPassword = "";
        private String studentPhone = "13800000000";
        private String studentPassword = "Student@123";
    }

    /**
     * OpenAI 兼容的对话模型配置。未配置时面试追问与报告自动使用规则兜底。
     */
    @Data
    public static class Ai {
        private boolean enabled = false;
        private String baseUrl;
        private String apiKey;
        private String model;
        /** 视觉模型，用于题目截图识别；留空时回退到 model。 */
        private String visionModel;
        private Duration timeout = Duration.ofSeconds(45);
    }

    /**
     * 报告 PDF 渲染配置。font-path 可指向 TTF/TTC/OTF；TTC 可用 "path,index" 指定字体序号。
     */
    @Data
    public static class Pdf {
        private String fontPath;
    }
}