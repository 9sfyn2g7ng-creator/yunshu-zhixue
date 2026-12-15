package com.yunshu.zhixue.modules.analytics.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.analytics.dto.DashboardQuery;
import com.yunshu.zhixue.modules.analytics.dto.DashboardSummaryResponse;
import com.yunshu.zhixue.modules.analytics.dto.DashboardSummaryResponse.DirectionCompletion;
import com.yunshu.zhixue.modules.analytics.dto.DashboardTrendResponse;
import com.yunshu.zhixue.modules.analytics.dto.DashboardTrendResponse.TrendPoint;
import com.yunshu.zhixue.modules.analytics.mapper.DashboardMapper;
import com.yunshu.zhixue.modules.analytics.mapper.row.ActivityRow;
import com.yunshu.zhixue.modules.analytics.mapper.row.CourseViewRow;
import com.yunshu.zhixue.modules.analytics.mapper.row.ExamStatsRow;
import com.yunshu.zhixue.modules.analytics.mapper.row.InterviewStatsRow;
import com.yunshu.zhixue.modules.analytics.mapper.row.PracticeStatsRow;
import com.yunshu.zhixue.modules.analytics.mapper.row.StageCompletionRow;
import com.yunshu.zhixue.modules.analytics.mapper.row.StudentStatsRow;
import com.yunshu.zhixue.modules.analytics.mapper.row.TrendRow;
import com.yunshu.zhixue.modules.identity.dto.FileAssetResponse;
import com.yunshu.zhixue.modules.identity.service.AuditLogService;
import com.yunshu.zhixue.modules.platform.file.ExportFileService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final int DEFAULT_RANGE_DAYS = 30;
    private static final int MAX_RANGE_DAYS = 366;
    private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final DashboardMapper dashboardMapper;
    private final ExportFileService exportFileService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public DashboardSummaryResponse summary(DashboardQuery query) {
        Range range = normalize(query);
        Long directionId = resolveDirectionId(query);
        Long stageId = query.stageId();

        StudentStatsRow students = dashboardMapper.selectStudentStats(range.start(), range.end());
        ActivityRow activity = dashboardMapper.selectActivity(
                range.to().minusDays(6).atStartOfDay(),
                range.to().atStartOfDay(),
                range.to().plusDays(1).atStartOfDay());

        long completedCourses = dashboardMapper.countCompletedCourses(
                range.start(), range.end(), directionId, stageId);
        CompletionSummary completion = completionSummary(
                dashboardMapper.selectStageCompletion(directionId, stageId));

        PracticeStatsRow practice = dashboardMapper.selectPracticeStats(
                range.start(), range.end(), directionId, stageId);
        ExamStatsRow exam = dashboardMapper.selectExamStats(
                range.start(), range.end(), directionId, stageId);
        long wrongTotal = dashboardMapper.countWrongQuestions(directionId, stageId);

        InterviewStatsRow interview = dashboardMapper.selectInterviewStats(
                range.start(), range.end(), directionId);
        List<DashboardSummaryResponse.CourseView> courseViews = dashboardMapper
                .selectCourseViews(directionId, stageId).stream()
                .map(row -> new DashboardSummaryResponse.CourseView(
                        String.valueOf(row.getCourseId()),
                        row.getCourseName(),
                        row.getDirectionName(),
                        row.getStageName(),
                        value(row.getViewerCount()),
                        value(row.getCompletedCount())))
                .toList();

        return new DashboardSummaryResponse(
                new DashboardSummaryResponse.Students(
                        value(students == null ? null : students.getTotalRegistered()),
                        value(students == null ? null : students.getActiveStudents()),
                        value(students == null ? null : students.getCancelledStudents()),
                        value(students == null ? null : students.getNewStudents())),
                new DashboardSummaryResponse.Activity(
                        value(activity == null ? null : activity.getDau()),
                        value(activity == null ? null : activity.getWau())),
                new DashboardSummaryResponse.Learning(
                        completedCourses,
                        completion.stageRate(),
                        completion.directionRate(),
                        completion.directions()),
                new DashboardSummaryResponse.Practice(
                        value(practice == null ? null : practice.getPracticeCount()),
                        value(practice == null ? null : practice.getExamCount()),
                        exam == null ? null : exam.getAvgScore(),
                        exam == null || exam.getPassRate() == null
                                ? 0 : exam.getPassRate().setScale(0, RoundingMode.HALF_UP).intValue(),
                        wrongTotal),
                new DashboardSummaryResponse.Interview(
                        value(interview == null ? null : interview.getInterviewCount()),
                        interview == null ? null : interview.getAvgTotalScore(),
                        interview == null ? null : interview.getAvgBasicScore(),
                        interview == null ? null : interview.getAvgProjectScore(),
                        interview == null ? null : interview.getAvgExpressionScore(),
                        value(interview == null ? null : interview.getReportDownloadCount())),
                courseViews,
                new DashboardSummaryResponse.Meta(
                        range.from().toString(),
                        range.to().toString(),
                        toId(query.directionId()),
                        toId(stageId),
                        true));
    }

    public DashboardTrendResponse trends(DashboardQuery query, String metric) {
        Range range = normalize(query);
        String normalizedMetric = normalizeMetric(metric);
        Long directionId = resolveDirectionId(query);
        Long stageId = query.stageId();

        List<TrendRow> rows = switch (normalizedMetric) {
            case "active_users" -> dashboardMapper.selectActiveTrend(range.start(), range.end());
            case "practice_count" -> dashboardMapper.selectPracticeTrend(
                    range.start(), range.end(), directionId, stageId);
            case "interview_count" -> dashboardMapper.selectInterviewTrend(
                    range.start(), range.end(), directionId);
            default -> throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "趋势指标不合法");
        };
        Map<LocalDate, Long> values = new LinkedHashMap<>();
        for (TrendRow row : rows) {
            values.put(row.getDay(), value(row.getValue()));
        }
        List<TrendPoint> points = new ArrayList<>();
        LocalDate day = range.from();
        while (!day.isAfter(range.to())) {
            points.add(new TrendPoint(day.toString(), values.getOrDefault(day, 0L)));
            day = day.plusDays(1);
        }
        return new DashboardTrendResponse(normalizedMetric, points);
    }

    public FileAssetResponse export(DashboardQuery query, AuthPrincipal principal,
                                    HttpServletRequest request) {
        DashboardSummaryResponse summary = summary(query);
        byte[] content = toCsv(summary);
        FileAssetResponse file = exportFileService.store(
                principal,
                "数据看板_" + LocalDateTime.now(TimeUtil.SHANGHAI).format(FILE_STAMP) + ".csv",
                "text/csv; charset=utf-8",
                "csv",
                content);
        String detail = null;
        try {
            detail = objectMapper.writeValueAsString(Map.of(
                    "date_from", summary.meta().dateFrom(),
                    "date_to", summary.meta().dateTo()));
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize dashboard export audit detail");
        }
        auditLogService.record(principal.id(), "export", "dashboard", null, detail, request);
        return file;
    }

    private byte[] toCsv(DashboardSummaryResponse summary) {
        StringBuilder csv = new StringBuilder("﻿");
        csv.append("指标,数值\r\n");
        append(csv, "统计范围", summary.meta().dateFrom() + " 至 " + summary.meta().dateTo());
        append(csv, "总注册学员", summary.students().totalRegistered());
        append(csv, "有效学员", summary.students().activeStudents());
        append(csv, "已注销学员", summary.students().cancelledStudents());
        append(csv, "新增学员", summary.students().newStudents());
        append(csv, "日活学员", summary.activity().dau());
        append(csv, "周活学员", summary.activity().wau());
        append(csv, "已学完课程", summary.learning().completedCourses());
        append(csv, "阶段完成率(%)", summary.learning().stageCompletionRate());
        append(csv, "方向完成率(%)", summary.learning().directionCompletionRate());
        for (DirectionCompletion direction : summary.learning().directions()) {
            append(csv, "方向完成率 · " + direction.name() + "(%)", direction.completionRate());
        }
        append(csv, "练习次数", summary.practice().practiceCount());
        append(csv, "模考次数", summary.practice().examCount());
        append(csv, "模考平均分", summary.practice().examAvgScore());
        append(csv, "模考及格率(%)", summary.practice().examPassRate());
        append(csv, "错题总数", summary.practice().wrongTotal());
        append(csv, "面试次数", summary.interview().interviewCount());
        append(csv, "面试平均分", summary.interview().avgTotalScore());
        append(csv, "基础知识均分", summary.interview().avgBasicScore());
        append(csv, "项目经验均分", summary.interview().avgProjectScore());
        append(csv, "表达逻辑均分", summary.interview().avgExpressionScore());
        append(csv, "报告下载次数", summary.interview().reportDownloadCount());
        for (DashboardSummaryResponse.CourseView course : summary.courseViews()) {
            append(csv, "课程观看人数 · " + course.name(), course.viewerCount());
            append(csv, "课程完成人数 · " + course.name(), course.completedCount());
        }
        append(csv, "学习进度口径", "学员自报完成，不代表真实观看时长");
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void append(StringBuilder csv, String label, Object value) {
        csv.append(cell(label)).append(',').append(cell(value == null ? "" : String.valueOf(value)))
                .append("\r\n");
    }

    private String cell(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private CompletionSummary completionSummary(List<StageCompletionRow> rows) {
        Map<Long, DirectionAccumulator> directions = new LinkedHashMap<>();
        List<Integer> stageRates = new ArrayList<>();
        for (StageCompletionRow row : rows) {
            long started = value(row.getStartedStudents());
            long completed = value(row.getCompletedStudents());
            int rate = started == 0 ? 0 : (int) Math.round(completed * 100.0 / started);
            stageRates.add(rate);
            directions.computeIfAbsent(row.getDirectionId(), id ->
                            new DirectionAccumulator(String.valueOf(id), row.getDirectionName()))
                    .rates.add(rate);
        }
        int stageRate = average(stageRates);
        List<DirectionCompletion> directionItems = directions.values().stream()
                .map(item -> new DirectionCompletion(item.id, item.name, average(item.rates)))
                .toList();
        int directionRate = directionItems.isEmpty()
                ? 0
                : (int) Math.round(directionItems.stream()
                        .mapToInt(DirectionCompletion::completionRate).average().orElse(0));
        return new CompletionSummary(stageRate, directionRate, directionItems);
    }

    private int average(List<Integer> values) {
        if (values.isEmpty()) {
            return 0;
        }
        return (int) Math.round(values.stream().mapToInt(Integer::intValue).average().orElse(0));
    }

    private Long resolveDirectionId(DashboardQuery query) {
        Long directionId = query.directionId();
        if (query.stageId() != null) {
            Long stageDirectionId = dashboardMapper.selectStageDirectionId(query.stageId());
            if (stageDirectionId == null) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "阶段不存在");
            }
            if (directionId != null && !directionId.equals(stageDirectionId)) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "阶段不属于所选方向");
            }
            return stageDirectionId;
        }
        return directionId;
    }

    private Range normalize(DashboardQuery query) {
        LocalDate today = LocalDate.now(TimeUtil.SHANGHAI);
        LocalDate to = query.dateTo() == null ? today : query.dateTo();
        LocalDate from = query.dateFrom() == null
                ? to.minusDays(DEFAULT_RANGE_DAYS - 1L)
                : query.dateFrom();
        if (from.isAfter(to)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "开始日期不能晚于结束日期");
        }
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_RANGE_DAYS) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "统计范围不能超过 366 天");
        }
        return new Range(from, to, from.atStartOfDay(), to.plusDays(1).atStartOfDay());
    }

    private String normalizeMetric(String metric) {
        if (!"active_users".equals(metric)
                && !"practice_count".equals(metric)
                && !"interview_count".equals(metric)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "趋势指标不合法");
        }
        return metric;
    }

    private long value(Long value) {
        return value == null ? 0 : value;
    }

    private String toId(Long id) {
        return id == null ? null : String.valueOf(id);
    }

    private record Range(LocalDate from, LocalDate to, LocalDateTime start, LocalDateTime end) {
    }

    private record CompletionSummary(int stageRate, int directionRate,
                                     List<DirectionCompletion> directions) {
    }

    private static final class DirectionAccumulator {
        private final String id;
        private final String name;
        private final List<Integer> rates = new ArrayList<>();

        private DirectionAccumulator(String id, String name) {
            this.id = id;
            this.name = name;
        }
    }
}