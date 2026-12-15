package com.yunshu.zhixue.modules.interview.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("interview_report")
public class InterviewReport {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sessionId;
    private String reportNo;
    private BigDecimal totalScore;
    private BigDecimal basicScore;
    private BigDecimal projectScore;
    private BigDecimal expressionScore;
    private String strengths;
    private String weaknesses;
    private String suggestions;
    private String snapshot;
    private String promptVersion;
    private String modelName;
    private Long pdfFileId;
    private Integer downloadCount;
    private LocalDateTime generatedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}