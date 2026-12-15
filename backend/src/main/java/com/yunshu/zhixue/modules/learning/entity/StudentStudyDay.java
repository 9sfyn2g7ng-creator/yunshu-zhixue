package com.yunshu.zhixue.modules.learning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("student_study_day")
public class StudentStudyDay {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private LocalDate studyDate;
    private LocalDateTime createdAt;
}