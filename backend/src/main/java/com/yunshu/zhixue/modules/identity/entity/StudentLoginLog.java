package com.yunshu.zhixue.modules.identity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("student_login_log")
public class StudentLoginLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private String loginType;
    private LocalDateTime loginAt;
    private String ip;
    private String userAgent;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}