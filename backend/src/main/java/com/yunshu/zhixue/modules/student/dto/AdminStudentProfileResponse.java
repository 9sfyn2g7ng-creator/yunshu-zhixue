package com.yunshu.zhixue.modules.student.dto;

import java.time.OffsetDateTime;

/**
 * 后台学员详情中的账号信息；注销账号不返回账号类型与明文线索。
 */
public record AdminStudentProfileResponse(
        String id,
        String nickname,
        String avatarUrl,
        String accountMasked,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime lastLoginAt
) {
}