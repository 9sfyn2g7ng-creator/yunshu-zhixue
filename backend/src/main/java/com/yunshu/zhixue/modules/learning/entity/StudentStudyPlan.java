package com.yunshu.zhixue.modules.learning.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("student_study_plan")
public class StudentStudyPlan {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private Integer weeklyDays;
    private Integer weeklyCourses;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}