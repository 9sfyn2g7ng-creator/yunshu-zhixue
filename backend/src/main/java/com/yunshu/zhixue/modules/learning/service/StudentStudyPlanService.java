package com.yunshu.zhixue.modules.learning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.learning.dto.StudyPlanResponse;
import com.yunshu.zhixue.modules.learning.dto.StudyPlanUpdateRequest;
import com.yunshu.zhixue.modules.learning.entity.LearningRecord;
import com.yunshu.zhixue.modules.learning.entity.StudentStudyPlan;
import com.yunshu.zhixue.modules.learning.mapper.LearningRecordMapper;
import com.yunshu.zhixue.modules.learning.mapper.StudentStudyDayMapper;
import com.yunshu.zhixue.modules.learning.mapper.StudentStudyPlanMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentStudyPlanService {

    private static final int DEFAULT_WEEKLY_DAYS = 5;
    private static final int DEFAULT_WEEKLY_COURSES = 1;

    private final StudentStudyPlanMapper planMapper;
    private final StudentStudyDayMapper dayMapper;
    private final LearningRecordMapper recordMapper;

    public StudyPlanResponse get(Long studentId) {
        StudentStudyPlan plan = findPlan(studentId);
        int weeklyDays = plan == null ? DEFAULT_WEEKLY_DAYS : plan.getWeeklyDays();
        int weeklyCourses = plan == null ? DEFAULT_WEEKLY_COURSES : plan.getWeeklyCourses();
        return buildResponse(studentId, weeklyDays, weeklyCourses);
    }

    @Transactional
    public StudyPlanResponse update(Long studentId, StudyPlanUpdateRequest request) {
        StudentStudyPlan plan = findPlan(studentId);
        LocalDateTime now = LocalDateTime.now(TimeUtil.SHANGHAI);
        if (plan == null) {
            plan = new StudentStudyPlan();
            plan.setStudentId(studentId);
            plan.setWeeklyDays(request.weeklyDays());
            plan.setWeeklyCourses(request.weeklyCourses());
            plan.setCreatedAt(now);
            plan.setUpdatedAt(now);
            planMapper.insert(plan);
        } else {
            plan.setWeeklyDays(request.weeklyDays());
            plan.setWeeklyCourses(request.weeklyCourses());
            plan.setUpdatedAt(now);
            planMapper.updateById(plan);
        }
        return buildResponse(studentId, plan.getWeeklyDays(), plan.getWeeklyCourses());
    }

    private StudyPlanResponse buildResponse(Long studentId, int weeklyDays, int weeklyCourses) {
        LocalDate today = LocalDate.now(TimeUtil.SHANGHAI);
        LocalDate start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate end = start.plusDays(6);

        int studyDays = dayMapper.countDays(studentId, start, end);
        long completedCourses = recordMapper.selectCount(new LambdaQueryWrapper<LearningRecord>()
                .eq(LearningRecord::getStudentId, studentId)
                .isNotNull(LearningRecord::getCompletedAt)
                .ge(LearningRecord::getCompletedAt, start.atStartOfDay())
                .lt(LearningRecord::getCompletedAt, end.plusDays(1).atStartOfDay()));

        StudyPlanResponse.StreakStats streak = buildStreak(
                dayMapper.selectStudyDates(studentId), today);
        return new StudyPlanResponse(
                weeklyDays,
                weeklyCourses,
                new StudyPlanResponse.WeekStats(
                        start,
                        end,
                        studyDays,
                        (int) completedCourses,
                        percent(studyDays, weeklyDays),
                        percent((int) completedCourses, weeklyCourses)),
                streak);
    }

    private StudyPlanResponse.StreakStats buildStreak(List<LocalDate> dates, LocalDate today) {
        if (dates.isEmpty()) {
            return new StudyPlanResponse.StreakStats(0, 0);
        }
        int longest = 1;
        int run = 1;
        for (int i = 1; i < dates.size(); i++) {
            if (dates.get(i).equals(dates.get(i - 1).plusDays(1))) {
                run++;
            } else {
                run = 1;
            }
            longest = Math.max(longest, run);
        }

        LocalDate last = dates.get(dates.size() - 1);
        int current = 0;
        if (last.equals(today) || last.equals(today.minusDays(1))) {
            current = 1;
            for (int i = dates.size() - 1; i > 0; i--) {
                if (dates.get(i - 1).equals(dates.get(i).minusDays(1))) {
                    current++;
                } else {
                    break;
                }
            }
        }
        return new StudyPlanResponse.StreakStats(current, longest);
    }

    private int percent(int value, int goal) {
        if (goal <= 0) {
            return 0;
        }
        return Math.min(100, (int) Math.round(value * 100.0 / goal));
    }

    private StudentStudyPlan findPlan(Long studentId) {
        return planMapper.selectOne(new LambdaQueryWrapper<StudentStudyPlan>()
                .eq(StudentStudyPlan::getStudentId, studentId)
                .last("LIMIT 1"));
    }
}