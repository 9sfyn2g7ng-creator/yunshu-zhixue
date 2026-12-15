package com.yunshu.zhixue.modules.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("course")
public class Course {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long stageId;
    private String name;
    private String description;
    private String coverUrl;
    private Long coverFileId;
    private String bilibiliUrl;
    private String bvid;
    private Integer durationSeconds;
    private Integer videoCount;
    private String upName;
    private String difficulty;
    @TableField("tags")
    private String tagsJson;
    private Boolean isRequired;
    private Integer sortOrder;
    private String status;
    private Long createdBy;
    private Long updatedBy;
    private Long reviewedBy;
    private LocalDateTime reviewedAt;
    private String rejectReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}