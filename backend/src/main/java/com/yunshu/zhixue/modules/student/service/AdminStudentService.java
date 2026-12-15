package com.yunshu.zhixue.modules.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.crypto.ContactCryptoService;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.common.security.JwtService;
import com.yunshu.zhixue.common.security.RefreshTokenStore;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.identity.dto.AdminPasswordResetRequest;
import com.yunshu.zhixue.modules.identity.dto.FileAssetResponse;
import com.yunshu.zhixue.modules.identity.dto.StudentProfileResponse;
import com.yunshu.zhixue.modules.identity.entity.Student;
import com.yunshu.zhixue.modules.identity.mapper.StudentMapper;
import com.yunshu.zhixue.modules.identity.service.AccountSupport;
import com.yunshu.zhixue.modules.identity.service.AuditLogService;
import com.yunshu.zhixue.modules.identity.service.StudentAccountService;
import com.yunshu.zhixue.modules.platform.file.ExportFileService;
import com.yunshu.zhixue.modules.student.dto.AdminStudentDetailResponse;
import com.yunshu.zhixue.modules.student.dto.AdminStudentProfileResponse;
import com.yunshu.zhixue.modules.student.dto.AdminStudentQuery;
import com.yunshu.zhixue.modules.student.dto.AdminStudentStatsResponse;
import com.yunshu.zhixue.modules.student.dto.AdminStudentSummaryResponse;
import com.yunshu.zhixue.modules.student.dto.InterviewSessionResponse;
import com.yunshu.zhixue.modules.student.dto.InterviewSummaryResponse;
import com.yunshu.zhixue.modules.student.dto.LearningRecordResponse;
import com.yunshu.zhixue.modules.student.dto.LearningSummaryResponse;
import com.yunshu.zhixue.modules.student.dto.PracticeResultSummaryResponse;
import com.yunshu.zhixue.modules.student.dto.PracticeSessionResponse;
import com.yunshu.zhixue.modules.student.dto.PracticeSummaryResponse;
import com.yunshu.zhixue.modules.student.dto.StageProgressResponse;
import com.yunshu.zhixue.modules.student.mapper.AdminStudentMapper;
import com.yunshu.zhixue.modules.student.mapper.row.AdminInterviewSessionRow;
import com.yunshu.zhixue.modules.student.mapper.row.AdminLearningRecordRow;
import com.yunshu.zhixue.modules.student.mapper.row.AdminPracticeSessionRow;
import com.yunshu.zhixue.modules.student.mapper.row.InterviewSummaryRow;
import com.yunshu.zhixue.modules.student.mapper.row.PracticeSummaryRow;
import com.yunshu.zhixue.modules.student.mapper.row.StudentCountRow;
import com.yunshu.zhixue.modules.student.mapper.row.StudentDirectionProgressRow;
import com.yunshu.zhixue.modules.student.mapper.row.StudentStatusCountRow;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 后台学员管理：列表 / 详情 / 学习、刷题、面试记录 / 禁用启用 / 重置密码。
 * 联系方式只返回脱敏值，注销学员的账号信息不再解密。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminStudentService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final String STATUS_ACTIVE = "active";
    private static final String STATUS_DISABLED = "disabled";
    private static final String STATUS_CANCELLED = "cancelled";
    private static final String ROLE_SUPER_ADMIN = "super_admin";
    private static final Set<String> STUDENT_STATUSES =
            Set.of(STATUS_ACTIVE, STATUS_DISABLED, STATUS_CANCELLED);
    private static final Set<String> LEARNING_RECORD_STATUSES = Set.of("completed", "viewed");
    private static final DateTimeFormatter CSV_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final StudentMapper studentMapper;
    private final AdminStudentMapper adminStudentMapper;
    private final StudentAccountService accountService;
    private final ContactCryptoService crypto;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenStore refreshTokenStore;
    private final AuditLogService auditLogService;
    private final ExportFileService exportFileService;
    private final ObjectMapper objectMapper;

    public PageResult<AdminStudentSummaryResponse> list(AdminStudentQuery query) {
        PageWindow window = PageWindow.of(query.page(), query.pageSize());
        String status = normalizeStatusFilter(query.status());
        String keyword = normalizeKeyword(query.keyword());

        Page<Student> result = studentMapper.selectPage(
                new Page<>(window.page(), window.pageSize()), buildStudentQuery(keyword, status));
        return PageResult.of(summarize(result.getRecords()), result.getTotal(),
                window.page(), window.pageSize());
    }

    /**
     * 导出当前筛选条件下的全部学员，不只当前页；文件写入 file_asset 并返回 10 分钟签名链接。
     */
    public FileAssetResponse export(AdminStudentQuery query, AuthPrincipal principal,
                                    HttpServletRequest request) {
        String status = normalizeStatusFilter(query.status());
        String keyword = normalizeKeyword(query.keyword());
        List<Student> students = studentMapper.selectList(buildStudentQuery(keyword, status));
        List<AdminStudentSummaryResponse> rows = summarize(students);

        String stamp = LocalDateTime.now(TimeUtil.SHANGHAI).format(FILE_STAMP);
        FileAssetResponse file = exportFileService.store(
                principal,
                "学员列表_" + stamp + ".csv",
                "text/csv; charset=utf-8",
                "csv",
                toCsv(rows));

        Map<String, Object> detail = new HashMap<>();
        detail.put("rows", rows.size());
        detail.put("status", status == null ? "all" : status);
        audit(principal, "export", null, detail, request);
        return file;
    }

    private LambdaQueryWrapper<Student> buildStudentQuery(String keyword, String status) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Student::getStatus, status);
        }
        if (keyword != null) {
            String likePattern = "%" + keyword + "%";
            String accountHash = crypto.hmac(keyword);
            wrapper.and(w -> w.like(Student::getNickname, keyword)
                    .or().eq(Student::getPhoneHash, accountHash)
                    .or().eq(Student::getEmailHash, accountHash)
                    .or().apply("""
                            EXISTS (
                              SELECT 1 FROM learning_record lr
                              JOIN course c ON c.id = lr.course_id
                              JOIN learning_stage ls ON ls.id = c.stage_id
                              JOIN learning_direction ld ON ld.id = ls.direction_id
                              WHERE lr.student_id = student.id AND ld.name LIKE {0}
                            )
                            """, likePattern));
        }
        wrapper.orderByDesc(Student::getCreatedAt).orderByDesc(Student::getId);
        return wrapper;
    }

    private List<AdminStudentSummaryResponse> summarize(List<Student> students) {
        if (students.isEmpty()) {
            return List.of();
        }
        List<Long> ids = students.stream().map(Student::getId).toList();
        Map<Long, Long> completedCourses =
                toCountMap(adminStudentMapper.countCompletedCourses(ids));
        Map<Long, Long> practiceCounts =
                toCountMap(adminStudentMapper.countPracticeSessions(ids));
        Map<Long, Long> interviewCounts =
                toCountMap(adminStudentMapper.countInterviewSessions(ids));
        Map<Long, StudentDirectionProgressRow> directions =
                toDirectionMap(adminStudentMapper.selectDirectionProgress(ids));
        return students.stream()
                .map(student -> toSummary(student, completedCourses, practiceCounts,
                        interviewCounts, directions))
                .toList();
    }

    private byte[] toCsv(List<AdminStudentSummaryResponse> rows) {
        StringBuilder csv = new StringBuilder("﻿");
        csv.append("学员ID,昵称,登录账号,状态,最近学习方向,方向进度(%),已学完课程,练习/模考次数,面试次数,注册时间,最近登录\r\n");
        for (AdminStudentSummaryResponse row : rows) {
            csv.append(csvCell(row.id())).append(',')
                    .append(csvCell(row.nickname())).append(',')
                    .append(csvCell(row.accountMasked())).append(',')
                    .append(csvCell(statusLabel(row.status()))).append(',')
                    .append(csvCell(row.directionName())).append(',')
                    .append(csvCell(row.directionProgressPct() == null
                            ? "" : String.valueOf(row.directionProgressPct()))).append(',')
                    .append(csvCell(String.valueOf(row.completedCourses()))).append(',')
                    .append(csvCell(String.valueOf(row.practiceCount()))).append(',')
                    .append(csvCell(String.valueOf(row.interviewCount()))).append(',')
                    .append(csvCell(formatCsvTime(row.createdAt()))).append(',')
                    .append(csvCell(formatCsvTime(row.lastLoginAt()))).append("\r\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String csvCell(String value) {
        if (value == null) {
            return "\"\"";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private String formatCsvTime(OffsetDateTime value) {
        return value == null ? "" : value.atZoneSameInstant(TimeUtil.SHANGHAI).format(CSV_TIME);
    }

    private String statusLabel(String status) {
        if (STATUS_ACTIVE.equals(status)) {
            return "正常";
        }
        if (STATUS_DISABLED.equals(status)) {
            return "已禁用";
        }
        if (STATUS_CANCELLED.equals(status)) {
            return "已注销";
        }
        return status;
    }

    private String normalizeKeyword(String keyword) {
        return StringUtils.hasText(keyword) ? keyword.trim() : null;
    }

    public AdminStudentStatsResponse stats() {
        long active = 0;
        long disabled = 0;
        long cancelled = 0;
        for (StudentStatusCountRow row : adminStudentMapper.countByStatus()) {
            long total = row.getTotal() == null ? 0 : row.getTotal();
            if (STATUS_ACTIVE.equals(row.getStatus())) {
                active = total;
            } else if (STATUS_DISABLED.equals(row.getStatus())) {
                disabled = total;
            } else if (STATUS_CANCELLED.equals(row.getStatus())) {
                cancelled = total;
            }
        }
        return new AdminStudentStatsResponse(active + disabled + cancelled, active, disabled, cancelled);
    }

    public AdminStudentDetailResponse detail(Long id, AuthPrincipal principal) {
        Student student = requireStudent(id);
        StudentProfileResponse profile = accountService.toProfile(student);

        long completedCourses = countForStudent(adminStudentMapper.countCompletedCourses(List.of(id)));
        List<StageProgressResponse> stages = adminStudentMapper.selectStageProgress(id).stream()
                .map(row -> new StageProgressResponse(
                        String.valueOf(row.getDirectionId()),
                        row.getDirectionName(),
                        String.valueOf(row.getStageId()),
                        row.getStageName(),
                        nullToZero(row.getTotalRequired()),
                        nullToZero(row.getCompletedRequired()),
                        progressPct(row.getCompletedRequired(), row.getTotalRequired())))
                .toList();

        PracticeSummaryRow practice = adminStudentMapper.selectPracticeSummary(id);
        PracticeSummaryResponse practiceSummary = new PracticeSummaryResponse(
                practice == null ? 0 : nullToZero(practice.getPracticeCount()),
                practice == null ? 0 : nullToZero(practice.getExamCount()),
                adminStudentMapper.selectExamAvgScore(id),
                adminStudentMapper.countWrongQuestions(id));

        InterviewSummaryRow interview = adminStudentMapper.selectInterviewSummary(id);
        String latestReportId = ROLE_SUPER_ADMIN.equals(principal.role())
                ? toId(adminStudentMapper.selectLatestReportId(id))
                : null;
        InterviewSummaryResponse interviewSummary = new InterviewSummaryResponse(
                interview == null ? 0 : nullToZero(interview.getInterviewCount()),
                interview == null ? null : interview.getAvgTotalScore(),
                latestReportId);

        AdminStudentProfileResponse studentProfile = new AdminStudentProfileResponse(
                String.valueOf(student.getId()),
                profile.nickname(),
                profile.avatarUrl(),
                maskAccount(student),
                student.getStatus(),
                profile.createdAt(),
                profile.lastLoginAt());

        return new AdminStudentDetailResponse(studentProfile,
                new LearningSummaryResponse(completedCourses, stages),
                practiceSummary,
                interviewSummary);
    }

    public PageResult<LearningRecordResponse> learningRecords(Long id, String status,
                                                               int page, int pageSize) {
        requireStudent(id);
        PageWindow window = PageWindow.of(page, pageSize);
        String recordStatus = normalizeLearningRecordStatus(status);
        long total = adminStudentMapper.countLearningRecords(id, recordStatus);
        List<LearningRecordResponse> items = adminStudentMapper
                .selectLearningRecords(id, recordStatus, window.offset(), window.pageSize())
                .stream()
                .map(this::toLearningRecord)
                .toList();
        return PageResult.of(items, total, window.page(), window.pageSize());
    }

    public PageResult<PracticeSessionResponse> practiceSessions(Long id, int page, int pageSize) {
        requireStudent(id);
        PageWindow window = PageWindow.of(page, pageSize);
        long total = adminStudentMapper.countPracticeSessionRows(id);
        List<PracticeSessionResponse> items = adminStudentMapper
                .selectPracticeSessionRows(id, window.offset(), window.pageSize())
                .stream()
                .map(this::toPracticeSession)
                .toList();
        return PageResult.of(items, total, window.page(), window.pageSize());
    }

    public PageResult<InterviewSessionResponse> interviewSessions(Long id, int page, int pageSize) {
        requireStudent(id);
        PageWindow window = PageWindow.of(page, pageSize);
        long total = adminStudentMapper.countInterviewSessionRows(id);
        List<InterviewSessionResponse> items = adminStudentMapper
                .selectInterviewSessionRows(id, window.offset(), window.pageSize())
                .stream()
                .map(this::toInterviewSession)
                .toList();
        return PageResult.of(items, total, window.page(), window.pageSize());
    }

    @Transactional
    public void disable(Long id, AuthPrincipal principal, HttpServletRequest request) {
        Student student = requireStudent(id);
        if (STATUS_CANCELLED.equals(student.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "已注销学员不能禁用");
        }
        if (!STATUS_ACTIVE.equals(student.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "该学员已是禁用状态");
        }
        updateStatus(id, STATUS_ACTIVE, STATUS_DISABLED);
        refreshTokenStore.revokeAllIssuedBeforeNow(JwtService.SCOPE_STUDENT, id);
        audit(principal, "disable", String.valueOf(id), Map.of("status", STATUS_DISABLED), request);
    }

    @Transactional
    public void enable(Long id, AuthPrincipal principal, HttpServletRequest request) {
        Student student = requireStudent(id);
        if (!STATUS_DISABLED.equals(student.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "只有已禁用的学员可以启用");
        }
        updateStatus(id, STATUS_DISABLED, STATUS_ACTIVE);
        audit(principal, "enable", String.valueOf(id), Map.of("status", STATUS_ACTIVE), request);
    }

    @Transactional
    public void resetPassword(Long id, AdminPasswordResetRequest request, AuthPrincipal principal,
                              HttpServletRequest httpRequest) {
        Student student = requireStudent(id);
        if (STATUS_CANCELLED.equals(student.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "已注销学员不能重置密码");
        }
        Student patch = new Student();
        patch.setId(id);
        patch.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        studentMapper.updateById(patch);
        refreshTokenStore.revokeAllIssuedBeforeNow(JwtService.SCOPE_STUDENT, id);
        audit(principal, "reset_password", String.valueOf(id),
                Map.of("credential", "password"), httpRequest);
    }

    private void updateStatus(Long id, String expectedStatus, String nextStatus) {
        LambdaUpdateWrapper<Student> update = new LambdaUpdateWrapper<>();
        update.eq(Student::getId, id)
                .eq(Student::getStatus, expectedStatus)
                .set(Student::getStatus, nextStatus);
        if (studentMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "账号状态已变化，请刷新后重试");
        }
    }

    private AdminStudentSummaryResponse toSummary(Student student,
                                                  Map<Long, Long> completedCourses,
                                                  Map<Long, Long> practiceCounts,
                                                  Map<Long, Long> interviewCounts,
                                                  Map<Long, StudentDirectionProgressRow> directions) {
        StudentDirectionProgressRow direction = directions.get(student.getId());
        return new AdminStudentSummaryResponse(
                String.valueOf(student.getId()),
                student.getNickname(),
                maskAccount(student),
                student.getStatus(),
                TimeUtil.toOffset(student.getCreatedAt()),
                TimeUtil.toOffset(student.getLastLoginAt()),
                completedCourses.getOrDefault(student.getId(), 0L),
                practiceCounts.getOrDefault(student.getId(), 0L),
                interviewCounts.getOrDefault(student.getId(), 0L),
                direction == null ? null : String.valueOf(direction.getDirectionId()),
                direction == null ? null : direction.getDirectionName(),
                direction == null ? null : progressPct(direction.getCompletedRequired(), direction.getTotalRequired()));
    }

    private LearningRecordResponse toLearningRecord(AdminLearningRecordRow row) {
        return new LearningRecordResponse(
                String.valueOf(row.getCourseId()),
                row.getCourseName(),
                String.valueOf(row.getDirectionId()),
                row.getDirectionName(),
                String.valueOf(row.getStageId()),
                row.getStageName(),
                TimeUtil.toOffset(row.getLastViewedAt()),
                TimeUtil.toOffset(row.getCompletedAt()));
    }

    private PracticeSessionResponse toPracticeSession(AdminPracticeSessionRow row) {
        return new PracticeSessionResponse(
                String.valueOf(row.getId()),
                row.getMode(),
                row.getTitle(),
                row.getQuestionCount() == null ? 0 : row.getQuestionCount(),
                row.getStatus(),
                row.getGradingStatus(),
                row.getElapsedMs() == null ? 0 : row.getElapsedMs(),
                TimeUtil.toOffset(row.getSubmittedAt()),
                TimeUtil.toOffset(row.getCreatedAt()),
                TimeUtil.toOffset(row.getLastActivityAt()),
                toResultSummary(row));
    }

    private PracticeResultSummaryResponse toResultSummary(AdminPracticeSessionRow row) {
        if (!"submitted".equals(row.getStatus())) {
            return null;
        }
        int questionCount = row.getQuestionCount() == null ? 0 : row.getQuestionCount();
        int correctCount = row.getCorrectCount() == null ? 0 : row.getCorrectCount();
        Integer accuracy = questionCount == 0
                ? null
                : (int) Math.round(correctCount * 100.0 / questionCount);
        BigDecimal score = null;
        if ("exam".equals(row.getMode())
                && "completed".equals(row.getGradingStatus())
                && row.getTotalScore() != null
                && row.getTotalMax() != null
                && row.getTotalMax().compareTo(BigDecimal.ZERO) > 0) {
            score = row.getTotalScore()
                    .multiply(BigDecimal.valueOf(100))
                    .divide(row.getTotalMax(), 1, RoundingMode.HALF_UP);
        }
        Integer total = "exam".equals(row.getMode()) ? 100 : questionCount;
        return new PracticeResultSummaryResponse(correctCount, accuracy, score, total);
    }

    private InterviewSessionResponse toInterviewSession(AdminInterviewSessionRow row) {
        return new InterviewSessionResponse(
                String.valueOf(row.getId()),
                String.valueOf(row.getDirectionId()),
                row.getDirectionName(),
                row.getDifficulty(),
                row.getPosition(),
                row.getRound(),
                row.getStatus(),
                row.getTotalScore(),
                TimeUtil.toOffset(row.getStartedAt()),
                TimeUtil.toOffset(row.getSubmittedAt()),
                TimeUtil.toOffset(row.getCreatedAt()));
    }

    private Student requireStudent(Long id) {
        Student student = studentMapper.selectById(id);
        if (student == null) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "学员不存在");
        }
        return student;
    }

    private String normalizeStatusFilter(String status) {
        if (!StringUtils.hasText(status) || "all".equals(status)) {
            return null;
        }
        if (!STUDENT_STATUSES.contains(status)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "学员状态不合法");
        }
        return status;
    }

    private String normalizeLearningRecordStatus(String status) {
        if (!StringUtils.hasText(status) || "all".equals(status)) {
            return null;
        }
        if (!LEARNING_RECORD_STATUSES.contains(status)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "学习记录状态不合法");
        }
        return status;
    }

    private String maskAccount(Student student) {
        if (STATUS_CANCELLED.equals(student.getStatus())
                || (student.getPhoneHash() == null && student.getEmailHash() == null)) {
            return "已注销";
        }
        try {
            String accountType = AccountSupport.accountTypeOf(student);
            String account = AccountSupport.ciphertextAccount(student, crypto);
            return crypto.mask(accountType, account);
        } catch (RuntimeException ex) {
            log.warn("Failed to decrypt contact for student {}", student.getId());
            return "***";
        }
    }

    private Map<Long, Long> toCountMap(List<StudentCountRow> rows) {
        Map<Long, Long> map = new HashMap<>();
        for (StudentCountRow row : rows) {
            map.put(row.getStudentId(), nullToZero(row.getTotal()));
        }
        return map;
    }

    private Map<Long, StudentDirectionProgressRow> toDirectionMap(List<StudentDirectionProgressRow> rows) {
        Map<Long, StudentDirectionProgressRow> map = new HashMap<>();
        for (StudentDirectionProgressRow row : rows) {
            map.put(row.getStudentId(), row);
        }
        return map;
    }

    private long countForStudent(List<StudentCountRow> rows) {
        return rows.isEmpty() ? 0 : nullToZero(rows.get(0).getTotal());
    }

    private int progressPct(Long completed, Long total) {
        long totalValue = nullToZero(total);
        if (totalValue == 0) {
            return 0;
        }
        return (int) Math.round(nullToZero(completed) * 100.0 / totalValue);
    }

    private long nullToZero(Long value) {
        return value == null ? 0 : value;
    }

    private String toId(Long value) {
        return value == null ? null : String.valueOf(value);
    }

    private void audit(AuthPrincipal principal, String action, String objectId,
                       Map<String, Object> detail, HttpServletRequest request) {
        String detailJson = null;
        try {
            detailJson = objectMapper.writeValueAsString(detail);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize student audit detail, action={}, objectId={}", action, objectId);
        }
        auditLogService.record(principal.id(), action, "student", objectId, detailJson, request);
    }

    private record PageWindow(int page, int pageSize, int offset) {

        static PageWindow of(int page, int pageSize) {
            int normalizedPage = page <= 0 ? 1 : page;
            int normalizedSize = pageSize <= 0
                    ? DEFAULT_PAGE_SIZE
                    : Math.min(pageSize, MAX_PAGE_SIZE);
            return new PageWindow(normalizedPage, normalizedSize,
                    (normalizedPage - 1) * normalizedSize);
        }
    }
}