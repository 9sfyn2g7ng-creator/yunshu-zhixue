package com.yunshu.zhixue.modules.identity.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.JwtService;
import com.yunshu.zhixue.common.security.RefreshTokenStore;
import com.yunshu.zhixue.common.security.TokenCookieService;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.identity.dto.StudentProfileResponse;
import com.yunshu.zhixue.modules.identity.entity.FileAsset;
import com.yunshu.zhixue.modules.identity.entity.Student;
import com.yunshu.zhixue.modules.identity.mapper.FileAssetMapper;
import com.yunshu.zhixue.modules.identity.mapper.StudentMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 学员个人资料：昵称、头像与账号注销。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StudentProfileService {

    private static final int MAX_NICKNAME_LENGTH = 50;
    private static final String CANCELLED_NICKNAME = "已注销学员";

    private final StudentMapper studentMapper;
    private final FileAssetMapper fileAssetMapper;
    private final StudentAccountService accountService;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenStore refreshTokenStore;
    private final TokenCookieService cookieService;

    @Transactional
    public StudentProfileResponse updateProfile(Long studentId, String nickname, Long avatarFileId) {
        Student student = accountService.requireById(studentId);
        boolean updateNickname = nickname != null;
        boolean updateAvatar = avatarFileId != null;
        if (!updateNickname && !updateAvatar) {
            throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR,
                    "没有需要修改的资料");
        }

        LambdaUpdateWrapper<Student> update = new LambdaUpdateWrapper<Student>()
                .eq(Student::getId, studentId);
        if (updateNickname) {
            String value = nickname.trim();
            if (value.isEmpty()) {
                throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR, "昵称不能为空");
            }
            if (value.length() > MAX_NICKNAME_LENGTH) {
                throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR,
                        "昵称不能超过 " + MAX_NICKNAME_LENGTH + " 个字符");
            }
            update.set(Student::getNickname, value);
        }
        if (updateAvatar) {
            FileAsset asset = fileAssetMapper.selectById(avatarFileId);
            if (asset == null || !"avatar".equals(asset.getCategory())
                    || !studentId.equals(asset.getStudentId())) {
                throw BusinessException.unprocessable(ErrorCode.FILE_INVALID,
                        "头像文件不存在或不属于当前学员");
            }
            update.set(Student::getAvatarFileId, avatarFileId);
        }
        studentMapper.update(null, update);
        log.info("学生资料已更新 studentId={} nicknameChanged={} avatarChanged={}",
                studentId, updateNickname, updateAvatar);
        return accountService.toProfile(accountService.requireById(student.getId()));
    }

    @Transactional
    public void cancelAccount(Long studentId, String password, Boolean confirmation,
                              HttpServletResponse response) {
        Student student = accountService.requireById(studentId);
        if ("cancelled".equals(student.getStatus())) {
            cookieService.clearRefreshCookie(response, JwtService.SCOPE_STUDENT);
            return;
        }
        if (!"active".equals(student.getStatus())) {
            throw BusinessException.forbidden(ErrorCode.AUTH_ACCOUNT_DISABLED,
                    "当前账号状态不能注销");
        }
        if (!Boolean.TRUE.equals(confirmation)) {
            throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR,
                    "请确认注销账号");
        }
        if (!passwordEncoder.matches(password, student.getPasswordHash())) {
            throw BusinessException.unauthorized(ErrorCode.AUTH_INVALID_CREDENTIALS,
                    "当前密码不正确");
        }

        LocalDateTime now = LocalDateTime.now(TimeUtil.SHANGHAI);
        studentMapper.update(null, new LambdaUpdateWrapper<Student>()
                .eq(Student::getId, studentId)
                .set(Student::getStatus, "cancelled")
                .set(Student::getCancelledAt, now)
                .set(Student::getNickname, CANCELLED_NICKNAME)
                .set(Student::getPasswordHash, passwordEncoder.encode(UUID.randomUUID().toString()))
                .setSql("phone_enc = NULL, phone_hash = NULL, email_enc = NULL, "
                        + "email_hash = NULL, avatar_file_id = NULL, last_login_at = NULL"));

        refreshTokenStore.revokeAllIssuedBeforeNow(JwtService.SCOPE_STUDENT, studentId);
        cookieService.clearRefreshCookie(response, JwtService.SCOPE_STUDENT);
        log.info("学生账号已注销 studentId={}", studentId);
    }
}