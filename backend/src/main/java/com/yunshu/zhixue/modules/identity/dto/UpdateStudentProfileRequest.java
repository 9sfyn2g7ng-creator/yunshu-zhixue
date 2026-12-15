package com.yunshu.zhixue.modules.identity.dto;

import jakarta.validation.constraints.Size;

/**
 * 修改当前学员资料；nickname / avatarFileId 均可选，但不能同时为空。
 */
public record UpdateStudentProfileRequest(
        @Size(max = 50, message = "昵称不能超过 50 个字符")
        String nickname,
        Long avatarFileId
) {
}