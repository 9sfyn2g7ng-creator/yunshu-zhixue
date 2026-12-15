package com.yunshu.zhixue.modules.platform.imports.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("import_batch")
public class ImportBatch {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String importType;
    private String status;
    private Long fileId;
    private Integer totalRows;
    private Integer successRows;
    private Integer errorRows;
    private Long errorReportFileId;
    private Long createdBy;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}