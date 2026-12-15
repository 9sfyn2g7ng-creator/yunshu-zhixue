package com.yunshu.zhixue.common.crypto;

import com.yunshu.zhixue.config.AppProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * 手机号 / 邮箱的加密存储与检索哈希。
 * 数据库只保存 AES-256-GCM 密文与 HMAC-SHA256 哈希，不保存明文。
 */
@Service
@RequiredArgsConstructor
public class ContactCryptoService {

    private static final String AES_ALGORITHM = "AES";
    private static final String AES_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int GCM_IV_LENGTH_BYTES = 12;

    private final AppProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();
    private SecretKeySpec aesKey;
    private byte[] hmacKey;

    @PostConstruct
    void init() {
        String aesKeyBase64 = properties.getCrypto().getAesKey();
        String hmac = properties.getCrypto().getHmacKey();
        if (aesKeyBase64 == null || aesKeyBase64.isBlank() || hmac == null || hmac.isBlank()) {
            throw new IllegalStateException(
                    "CONTACT_AES_KEY / CONTACT_HMAC_KEY 未配置，拒绝启动以避免明文存储联系方式");
        }
        byte[] keyBytes = Base64.getDecoder().decode(aesKeyBase64);
        if (keyBytes.length != 32) {
            throw new IllegalStateException("CONTACT_AES_KEY 必须是 32 字节 AES-256 密钥的 base64");
        }
        this.aesKey = new SecretKeySpec(keyBytes, AES_ALGORITHM);
        this.hmacKey = hmac.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 用于唯一键与检索的 HMAC-SHA256，输出 64 位小写十六进制。
     */
    public String hmac(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hmacKey, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC 计算失败", ex);
        }
    }

    /**
     * AES-256-GCM 加密，输出 base64(IV || ciphertext || tag) 的字节。
     */
    public byte[] encrypt(String plaintext) {
        try {
            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] output = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, output, 0, iv.length);
            System.arraycopy(ciphertext, 0, output, iv.length, ciphertext.length);
            return Base64.getEncoder().encode(output);
        } catch (Exception ex) {
            throw new IllegalStateException("联系方式加密失败", ex);
        }
    }

    public String decrypt(byte[] stored) {
        if (stored == null) {
            return null;
        }
        try {
            byte[] decoded = Base64.getDecoder().decode(stored);
            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            System.arraycopy(decoded, 0, iv, 0, iv.length);
            byte[] ciphertext = new byte[decoded.length - iv.length];
            System.arraycopy(decoded, iv.length, ciphertext, 0, ciphertext.length);
            Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, aesKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new IllegalStateException("联系方式解密失败", ex);
        }
    }

    /**
     * 验证码只保存哈希：SHA-256(code + ":" + accountHash)。
     */
    public String hashCode(String code, String accountHash) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((code + ":" + accountHash).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception ex) {
            throw new IllegalStateException("验证码哈希计算失败", ex);
        }
    }

    public String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return "***";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    public String maskEmail(String email) {
        if (email == null) {
            return "***";
        }
        int at = email.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        return email.substring(0, 1) + "***" + email.substring(at);
    }

    public String mask(String accountType, String account) {
        return "email".equals(accountType) ? maskEmail(account) : maskPhone(account);
    }
}