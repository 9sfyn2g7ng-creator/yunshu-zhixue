package com.yunshu.zhixue.modules.practice.mapper.row;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class WrongQuestionRow {
    private Long questionId;
    private String type;
    private String stem;
    private Long courseId;
    private String courseName;
    private LocalDateTime lastWrongAt;
}