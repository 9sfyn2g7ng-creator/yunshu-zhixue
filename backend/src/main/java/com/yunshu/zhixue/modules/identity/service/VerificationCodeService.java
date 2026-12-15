package com.yunshu.zhixue.modules.identity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yunshu.zhixue.common.crypto.ContactCryptoService;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.redis.RateLimiter;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.config.AppProperties;
import com.yunshu.zhixue.modules.identity.entity.Student;
import com.yunshu.zhixue.modules.identity.mapper.StudentMapper;
import com.yunshu.zhixue.modules.identity.verification.PnsSmsSender;
import com.yunshu.zhixue.modules.identity.verification.VerificationCodeDispatcher;
import com.yunshu.zhixue.modules.system.service.SystemSettingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;

/**
 * 验证码发送与校验：只存哈希、一次性；有效期 / 重发间隔 / 单日上限读取系统设置。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VerificationCodeService {

    private static final Duration DAILY_WINDOW = Duration.ofDays(1);
    private static final int MAX_ATTEMPTS = 5;

    private final StringRedisTemplate redis;
    private final StudentMapper studentMapper;
    private final ContactCryptoService crypto;
    private final RateLimiter rateLimiter;
    private final AppProperties properties;
    private final SystemSettingService systemSettingService;
    private final VerificationCodeDispatcher codeDispatcher;
    private final PnsSmsSender pnsSmsSender;
    private final SecureRandom secureRandom = new SecureRandom();

    public SendResult send(String accountType, String account, String purpose) {
        String normalized = AccountSupport.normalize(accountType, account);
        String accountHash = crypto.hmac(normalized);
        Duration codeTtl = Duration.ofSeconds(systemSettingService.verificationCodeTtlSeconds());
        Duration resendCooldown = Duration.ofSeconds(systemSettingService.verificationCodeResendSeconds());
        int dailyLimit = systemSettingService.verificationCodeDailyLimit();
        if ("register".equals(purpose) && findStudent(accountHash) != null) {
            throw BusinessException.conflict(ErrorCode.AUTH_ACCOUNT_EXISTS, "该账号已注册，请直接登录");
        }

        String cooldownKey = cooldownKey(accountType, accountHash, purpose);
        rateLimiter.assertCooldown(cooldownKey, ErrorCode.AUTH_RATE_LIMITED, "验证码发送过于频繁，请稍后再试");

        String dailyKey = "vc:daily:" + accountHash + ":" + TimeUtil.todayKey();
        long dailyCount = rateLimiter.incrementDaily(dailyKey, DAILY_WINDOW);
        if (dailyCount > dailyLimit) {
            throw BusinessException.tooManyRequests(ErrorCode.AUTH_RATE_LIMITED,
                    "该账号今日验证码发送次数已达上限", 24 * 60 * 60);
        }

        String generated = generateCode();
        String codeKey = codeKey(accountType, accountHash, purpose);
        rateLimiter.set(cooldownKey, resendCooldown);

        String actualCode;
        try {
            actualCode = codeDispatcher.send(accountType, normalized, generated, purpose);
        } catch (BusinessException ex) {
            rateLimiter.clear(cooldownKey);
            throw ex;
        } catch (Exception ex) {
            rateLimiter.clear(cooldownKey);
            log.error("验证码发送失败 type={} purpose={} reason={}",
                    accountType, purpose, ex.getMessage());
            throw BusinessException.unavailable(ErrorCode.AUTH_CODE_SEND_FAILED,
                    "验证码发送失败，请稍后重试");
        }
        if (actualCode == null || actualCode.isBlank()) {
            rateLimiter.clear(cooldownKey);
            throw BusinessException.unavailable(ErrorCode.AUTH_CODE_SEND_FAILED,
                    "验证码发送失败，请稍后重试");
        }

        if (PnsSmsSender.SENTINEL.equals(actualCode)) {
            redis.opsForValue().set(codeKey, PnsSmsSender.SENTINEL, codeTtl);
        } else {
            redis.opsForValue().set(codeKey, crypto.hashCode(actualCode, accountHash), codeTtl);
        }
        redis.delete(attemptKey(accountType, accountHash, purpose));
        return new SendResult((int) codeTtl.toSeconds(), (int) resendCooldown.toSeconds());
    }

    public void verify(String accountType, String account, String purpose, String code) {
        String normalized = AccountSupport.normalize(accountType, account);
        String accountHash = crypto.hmac(normalized);
        String codeKey = codeKey(accountType, accountHash, purpose);
        String expected = redis.opsForValue().get(codeKey);
        if (expected == null) {
            throw BusinessException.unprocessable(ErrorCode.AUTH_CODE_EXPIRED, "验证码已过期，请重新获取");
        }

        String attemptKey = attemptKey(accountType, accountHash, purpose);
        long attempts = rateLimiter.increment(attemptKey,
                Duration.ofSeconds(systemSettingService.verificationCodeTtlSeconds()));
        if (attempts > MAX_ATTEMPTS) {
            redis.delete(codeKey);
            redis.delete(attemptKey);
            throw BusinessException.unprocessable(ErrorCode.AUTH_CODE_INVALID, "验证码错误次数过多，请重新获取");
        }

        if (PnsSmsSender.SENTINEL.equals(expected)) {
            if (!"phone".equals(accountType) || !pnsSmsSender.verify(normalized, code)) {
                throw BusinessException.unprocessable(ErrorCode.AUTH_CODE_INVALID, "验证码不正确");
            }
            redis.delete(codeKey);
            redis.delete(attemptKey);
            return;
        }

        String actual = crypto.hashCode(code, accountHash);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8))) {
            throw BusinessException.unprocessable(ErrorCode.AUTH_CODE_INVALID, "验证码不正确");
        }

        redis.delete(codeKey);
        redis.delete(attemptKey);
    }

    private Student findStudent(String accountHash) {
        return studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getPhoneHash, accountHash)
                .or()
                .eq(Student::getEmailHash, accountHash)
                .last("LIMIT 1"));
    }

    private String generateCode() {
        String fixed = properties.getAuth().getDevFixedCode();
        if (fixed != null && !fixed.isBlank()) {
            return fixed;
        }
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }

    private String codeKey(String accountType, String accountHash, String purpose) {
        return "vc:code:" + accountType + ":" + accountHash + ":" + purpose;
    }

    private String attemptKey(String accountType, String accountHash, String purpose) {
        return "vc:attempt:" + accountType + ":" + accountHash + ":" + purpose;
    }

    private String cooldownKey(String accountType, String accountHash, String purpose) {
        return "vc:cooldown:" + accountType + ":" + accountHash + ":" + purpose;
    }

    public record SendResult(int expiresIn, int retryAfter) {
    }
}