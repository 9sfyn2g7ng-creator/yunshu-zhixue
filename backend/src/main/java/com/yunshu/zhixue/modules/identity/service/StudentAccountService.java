package com.yunshu.zhixue.modules.identity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yunshu.zhixue.common.crypto.ContactCryptoService;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.storage.S3StorageService;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.identity.dto.StudentProfileResponse;
import com.yunshu.zhixue.modules.identity.entity.FileAsset;
import com.yunshu.zhixue.modules.identity.entity.Student;
import com.yunshu.zhixue.modules.identity.mapper.FileAssetMapper;
import com.yunshu.zhixue.modules.identity.mapper.StudentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class StudentAccountService {

    private final StudentMapper studentMapper;
    private final FileAssetMapper fileAssetMapper;
    private final ContactCryptoService crypto;
    private final S3StorageService storage;

    public Student findByAccount(String accountType, String normalizedAccount) {
        String accountHash = crypto.hmac(normalizedAccount);
        LambdaQueryWrapper<Student> query = new LambdaQueryWrapper<>();
        if ("phone".equals(accountType)) {
            query.eq(Student::getPhoneHash, accountHash);
        } else {
            query.eq(Student::getEmailHash, accountHash);
        }
        query.last("LIMIT 1");
        return studentMapper.selectOne(query);
    }

    public Student requireById(Long id) {
        Student student = studentMapper.selectById(id);
        if (student == null) {
            throw BusinessException.unauthorized(ErrorCode.AUTH_TOKEN_EXPIRED, "登录状态已失效，请重新登录");
        }
        return student;
    }

    public StudentProfileResponse getProfile(Long id) {
        return toProfile(requireById(id));
    }

    public StudentProfileResponse toProfile(Student student) {
        String accountType = AccountSupport.accountTypeOf(student);
        String accountMasked = "***";
        try {
            String account = AccountSupport.ciphertextAccount(student, crypto);
            accountMasked = crypto.mask(accountType, account);
        } catch (RuntimeException ex) {
            log.warn("Failed to decrypt contact for student {}", student.getId());
        }

        String avatarUrl = null;
        if (student.getAvatarFileId() != null) {
            try {
                FileAsset asset = fileAssetMapper.selectById(student.getAvatarFileId());
                if (asset != null) {
                    avatarUrl = storage.presignedGetUrl(asset.getStoragePath());
                }
            } catch (RuntimeException ex) {
                log.warn("Failed to build avatar URL for student {}", student.getId());
            }
        }

        return new StudentProfileResponse(
                String.valueOf(student.getId()),
                student.getNickname(),
                student.getAvatarFileId() == null ? null : String.valueOf(student.getAvatarFileId()),
                avatarUrl,
                accountType,
                accountMasked,
                student.getStatus(),
                TimeUtil.toOffset(student.getCreatedAt()),
                TimeUtil.toOffset(student.getLastLoginAt()));
    }
}