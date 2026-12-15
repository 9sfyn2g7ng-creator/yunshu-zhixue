package com.yunshu.zhixue.modules.platform.imports.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("import_error_row")
public class ImportErrorRow {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long batchId;
    private Integer rowNo;
    @TableField("errors")
    private String errorsJson;
    @TableField("raw_data")
    private String rawDataJson;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}