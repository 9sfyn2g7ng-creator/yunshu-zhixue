package com.yunshu.zhixue.modules.learning.service;

import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.learning.mapper.StudentStudyDayMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * 学习活跃日记录：进入课程、标记学完、提交练习或面试时调用。
 */
@Service
@RequiredArgsConstructor
public class StudentStudyActivityService {

    private final StudentStudyDayMapper dayMapper;

    public void recordToday(Long studentId) {
        dayMapper.insertIgnore(studentId, LocalDate.now(TimeUtil.SHANGHAI));
    }
}