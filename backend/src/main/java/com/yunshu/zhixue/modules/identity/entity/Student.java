package com.yunshu.zhixue.modules.identity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("student")
public class Student {

    @TableId(type = IdType.AUTO)
    private Long id;
    private byte[] phoneEnc;
    private String phoneHash;
    private byte[] emailEnc;
    private String emailHash;
    private String passwordHash;
    private String nickname;
    private Long avatarFileId;
    private String status;
    private LocalDateTime cancelledAt;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}