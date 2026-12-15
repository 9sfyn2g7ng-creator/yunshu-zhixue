package com.yunshu.zhixue.modules.identity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("file_asset")
public class FileAsset {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String category;
    private String storagePath;
    private String originalName;
    private String mimeType;
    private Long sizeBytes;
    private String sha256;
    private String accessScope;
    private Long studentId;
    private Long adminUserId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}