package com.yunshu.zhixue.modules.identity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("operation_log")
public class OperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long adminUserId;
    private String action;
    private String objectType;
    private String objectId;
    /** JSON 字符串；不得包含敏感明文。 */
    private String detail;
    private String requestId;
    private String ip;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
    private Long deletedBy;
    private LocalDateTime updatedAt;
}