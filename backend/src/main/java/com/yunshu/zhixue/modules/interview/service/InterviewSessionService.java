package com.yunshu.zhixue.modules.interview.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.api.ErrorDetail;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.learning.service.StudentStudyActivityService;
import com.yunshu.zhixue.modules.interview.dto.FollowUpAnswerRequest;
import com.yunshu.zhixue.modules.interview.dto.InterviewAnswerSubmitResponse;
import com.yunshu.zhixue.modules.interview.dto.InterviewNextResponse;
import com.yunshu.zhixue.modules.interview.dto.InterviewReportResponse;
import com.yunshu.zhixue.modules.interview.dto.InterviewReportStatusResponse;
import com.yunshu.zhixue.modules.interview.dto.InterviewSessionSummaryResponse;
import com.yunshu.zhixue.modules.interview.dto.InterviewSessionView;
import com.yunshu.zhixue.modules.interview.dto.InterviewSubmitResponse;
import com.yunshu.zhixue.modules.interview.dto.SubmitInterviewAnswerRequest;
import com.yunshu.zhixue.modules.interview.entity.InterviewAnswer;
import com.yunshu.zhixue.modules.interview.entity.InterviewReport;
import com.yunshu.zhixue.modules.interview.entity.InterviewSession;
import com.yunshu.zhixue.modules.interview.entity.InterviewSessionQuestion;
import com.yunshu.zhixue.modules.interview.mapper.InterviewAnswerMapper;
import com.yunshu.zhixue.modules.interview.mapper.InterviewReportMapper;
import com.yunshu.zhixue.modules.interview.mapper.InterviewSessionMapper;
import com.yunshu.zhixue.modules.interview.mapper.InterviewSessionQuestionMapper;
import com.yunshu.zhixue.modules.interview.mapper.row.InterviewQuestionRow;
import com.yunshu.zhixue.modules.interview.mapper.row.InterviewSessionSummaryRow;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * AI 面试会话：作答、追问、交卷与报告状态。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewSessionService {

    private static final int TOTAL_QUESTIONS = 5;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int MAX_ANSWER_LENGTH = 5000;
    private static final Set<String> STATUSES = Set.of(
            "in_progress", "generating", "completed", "failed", "expired");
    private static final List<String> SUBMITTED_STATUSES = List.of("generating", "completed", "failed");

    private final InterviewSessionMapper sessionMapper;
    private final InterviewSessionQuestionMapper sessionQuestionMapper;
    private final InterviewAnswerMapper answerMapper;
    private final InterviewReportMapper reportMapper;
    private final InterviewAiService aiService;
    private final InterviewSessionViewAssembler viewAssembler;
    private final StudentStudyActivityService activityService;
    private final ObjectMapper objectMapper;

    public PageResult<InterviewSessionSummaryResponse> list(Long studentId, String status,
                                                            Long directionId, Integer page, Integer pageSize) {
        int targetPage = page == null || page < 1 ? 1 : page;
        int targetSize = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE
                : Math.min(pageSize, MAX_PAGE_SIZE);
        String normalizedStatus = normalizeStatus(status);
        long total = sessionMapper.countSummaries(studentId, normalizedStatus, directionId);
        List<InterviewSessionSummaryRow> rows = sessionMapper.selectSummaries(studentId,
                normalizedStatus, directionId, (long) (targetPage - 1) * targetSize, targetSize);
        List<InterviewSessionSummaryResponse> items = rows.stream().map(this::toSummary).toList();
        return PageResult.of(items, total, targetPage, targetSize);
    }

    @Transactional
    public InterviewSessionView get(Long studentId, Long sessionId) {
        InterviewSession session = requireSession(studentId, sessionId);
        if ("in_progress".equals(session.getStatus())) {
            normalizeProgress(session, sessionQuestionMapper.selectSessionQuestions(sessionId));
        }
        return viewAssembler.toView(session);
    }

    @Transactional
    public InterviewAnswerSubmitResponse submitAnswer(Long studentId, Long sessionId,
                                                      SubmitInterviewAnswerRequest request) {
        InterviewSession session = requireSession(studentId, sessionId);
        assertInProgress(session);
        if (request.questionId() == null) {
            throw BusinessException.unprocessable(ErrorCode.INTERVIEW_ANSWER_INVALID, "缺少题目 ID");
        }
        List<InterviewQuestionRow> rows = sessionQuestionMapper.selectSessionQuestions(sessionId);
        normalizeProgress(session, rows);
        InterviewQuestionRow row = findSlot(rows, request.questionId());
        String text = normalizeAnswerText(request.answerText());
        LocalDateTime now = LocalDateTime.now(TimeUtil.SHANGHAI);

        if (row.getAnswerText() != null) {
            if (!row.getAnswerText().equals(text)) {
                throw BusinessException.conflict(ErrorCode.INTERVIEW_ANSWER_IMMUTABLE,
                        "每题提交后不可修改");
            }
            if (row.getFollowUpQuestion() == null) {
                // 上次追问生成失败：重新生成，不重复保存作答
                return resolveFollowUp(session, row, now);
            }
            return answerResponse(session, rows, row);
        }
        if (row.getSortOrder() != session.getCurrentIndex()) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "请先完成当前题目");
        }

        InterviewAnswer answer = new InterviewAnswer();
        answer.setSessionId(sessionId);
        answer.setSessionQuestionId(row.getSessionQuestionId());
        answer.setQuestionId(row.getQuestionId());
        answer.setAnswerText(text);
        answer.setAnsweredAt(now);
        answerMapper.insert(answer);
        row.setAnswerId(answer.getId());
        row.setAnswerText(text);
        row.setFollowUpQuestion(null);
        row.setAnsweredAt(now);
        return resolveFollowUp(session, row, now);
    }

    /**
     * 兼容旧版追问接口：追问现在是一个独立题目槽，这里按普通作答处理。
     */
    @Deprecated
    @Transactional
    public InterviewNextResponse submitFollowUp(Long studentId, Long sessionId, Long questionId,
                                                FollowUpAnswerRequest request) {
        if (request == null) {
            throw BusinessException.unprocessable(ErrorCode.INTERVIEW_ANSWER_INVALID,
                    "追问回答不能为空");
        }
        InterviewAnswerSubmitResponse result = submitAnswer(studentId, sessionId,
                new SubmitInterviewAnswerRequest(questionId, request.answerText()));
        return new InterviewNextResponse(result.nextQuestion(), result.currentIndex(),
                result.canSubmit());
    }

    /**
     * 当前题作答完成后决定是否生成追问：
     * 有追问则占用下一题号（替换最后一题），无追问则推进到下一题。
     */
    private InterviewAnswerSubmitResponse resolveFollowUp(InterviewSession session,
                                                          InterviewQuestionRow row,
                                                          LocalDateTime now) {
        Long sessionId = session.getId();
        // 追问本身不再生成追问；追问之后必须回到题库主问题。
        if ("follow_up".equals(row.getQuestionType())) {
            markFollowUp(row, "");
            advanceToNext(session, row, now);
            return answerResponse(session, sessionQuestionMapper.selectSessionQuestions(sessionId), row);
        }
        boolean lastQuestion = row.getSortOrder() >= TOTAL_QUESTIONS - 1;
        if (lastQuestion) {
            markFollowUp(row, "");
            advanceToNext(session, row, now);
            return answerResponse(session, sessionQuestionMapper.selectSessionQuestions(sessionId), row);
        }

        String followUp;
        try {
            followUp = aiService.generateFollowUp(row.getQuestionText(), row.getReferenceAnswer(),
                    row.getFollowUpHint(), row.getAnswerText());
        } catch (Exception ex) {
            log.warn("追问生成失败 sessionId={} slot={}", sessionId, row.getSessionQuestionId(), ex);
            touch(session, now);
            throw new BusinessException(ErrorCode.INTERVIEW_FOLLOW_UP_FAILED,
                    HttpStatus.SERVICE_UNAVAILABLE, "追问生成失败，请重试",
                    List.of(new ErrorDetail("answer_saved", "true"),
                            new ErrorDetail("retryable", "true")));
        }

        if (!StringUtils.hasText(followUp)) {
            markFollowUp(row, "");
            advanceToNext(session, row, now);
            return answerResponse(session, sessionQuestionMapper.selectSessionQuestions(sessionId), row);
        }

        markFollowUp(row, followUp);
        insertFollowUpSlot(sessionId, row, followUp);
        advanceToNext(session, row, now);
        List<InterviewQuestionRow> refreshed = sessionQuestionMapper.selectSessionQuestions(sessionId);
        return answerResponse(session, refreshed, row);
    }

    private void markFollowUp(InterviewQuestionRow row, String followUp) {
        InterviewAnswer update = new InterviewAnswer();
        update.setId(row.getAnswerId());
        update.setFollowUpQuestion(followUp);
        answerMapper.updateById(update);
        row.setFollowUpQuestion(followUp);
    }

    /**
     * 追问占用下一题号：删除最后一题，后续题目后移，再插入追问槽，保证始终 5 题。
     */
    private void insertFollowUpSlot(Long sessionId, InterviewQuestionRow parent, String followUp) {
        List<InterviewQuestionRow> rows = sessionQuestionMapper.selectSessionQuestions(sessionId);
        InterviewQuestionRow last = rows.stream()
                .filter(item -> item.getSortOrder() == TOTAL_QUESTIONS - 1)
                .findFirst()
                .orElseThrow(() -> BusinessException.conflict(
                        ErrorCode.STATE_CONFLICT, "面试题目状态异常"));
        if (last.getAnswerText() != null) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "面试题目状态异常");
        }
        answerMapper.delete(new LambdaQueryWrapper<InterviewAnswer>()
                .eq(InterviewAnswer::getSessionQuestionId, last.getSessionQuestionId()));
        sessionQuestionMapper.deleteById(last.getSessionQuestionId());

        for (int sort = TOTAL_QUESTIONS - 2; sort > parent.getSortOrder(); sort--) {
            final int from = sort;
            final int to = sort + 1;
            rows.stream()
                    .filter(item -> item.getSortOrder() == from)
                    .findFirst()
                    .ifPresent(item -> {
                        InterviewSessionQuestion update = new InterviewSessionQuestion();
                        update.setId(item.getSessionQuestionId());
                        update.setSortOrder(to);
                        sessionQuestionMapper.updateById(update);
                    });
        }

        InterviewSessionQuestion link = new InterviewSessionQuestion();
        link.setSessionId(sessionId);
        link.setParentId(parent.getSessionQuestionId());
        link.setQuestionType("follow_up");
        link.setQuestionText(followUp);
        link.setReferenceAnswer(parent.getReferenceAnswer());
        link.setSortOrder(parent.getSortOrder() + 1);
        sessionQuestionMapper.insert(link);
    }

    @Transactional
    public void abandon(Long studentId, Long sessionId) {
        InterviewSession session = requireSession(studentId, sessionId);
        if ("expired".equals(session.getStatus())) {
            throw BusinessException.conflict(ErrorCode.INTERVIEW_SESSION_EXPIRED, "面试已过期");
        }
        if (!"in_progress".equals(session.getStatus())) {
            throw BusinessException.conflict(ErrorCode.INTERVIEW_ALREADY_SUBMITTED, "面试已交卷，不能结束");
        }
        answerMapper.delete(new LambdaQueryWrapper<InterviewAnswer>()
                .eq(InterviewAnswer::getSessionId, sessionId));
        sessionQuestionMapper.delete(new LambdaQueryWrapper<InterviewSessionQuestion>()
                .eq(InterviewSessionQuestion::getSessionId, sessionId));
        sessionMapper.deleteById(sessionId);
    }

    @Transactional
    public InterviewSubmitResponse submit(Long studentId, Long sessionId) {
        InterviewSession session = requireSession(studentId, sessionId);
        if (SUBMITTED_STATUSES.contains(session.getStatus())) {
            return new InterviewSubmitResponse(session.getStatus(), session.getStatus());
        }
        assertInProgress(session);
        List<InterviewQuestionRow> rows = sessionQuestionMapper.selectSessionQuestions(sessionId);
        if (!viewAssembler.canSubmit(rows)) {
            throw BusinessException.unprocessable(ErrorCode.INTERVIEW_NOT_COMPLETE,
                    "请先完成全部 5 道题");
        }
        session.setStatus("generating");
        session.setSubmittedAt(LocalDateTime.now(TimeUtil.SHANGHAI));
        session.setLastActivityAt(LocalDateTime.now(TimeUtil.SHANGHAI));
        sessionMapper.updateById(session);
        activityService.recordToday(studentId);
        return new InterviewSubmitResponse("generating", "generating");
    }

    @Transactional
    public InterviewReportStatusResponse report(Long studentId, Long sessionId) {
        InterviewSession session = requireSession(studentId, sessionId);
        if ("expired".equals(session.getStatus())) {
            throw BusinessException.conflict(ErrorCode.INTERVIEW_SESSION_EXPIRED, "面试已过期");
        }
        if ("in_progress".equals(session.getStatus())) {
            throw BusinessException.conflict(ErrorCode.INTERVIEW_REPORT_NOT_READY, "面试尚未交卷");
        }
        if ("generating".equals(session.getStatus())) {
            return new InterviewReportStatusResponse("generating", null, null);
        }
        if ("failed".equals(session.getStatus())) {
            return new InterviewReportStatusResponse("failed", ErrorCode.INTERVIEW_REPORT_FAILED, null);
        }
        InterviewReport report = reportMapper.selectOne(new LambdaQueryWrapper<InterviewReport>()
                .eq(InterviewReport::getSessionId, sessionId));
        if (report == null) {
            return new InterviewReportStatusResponse("failed", ErrorCode.INTERVIEW_REPORT_FAILED, null);
        }
        return new InterviewReportStatusResponse("completed", null, parseSnapshot(report));
    }

    @Transactional
    public InterviewSubmitResponse retryReport(Long studentId, Long sessionId) {
        InterviewSession session = requireSession(studentId, sessionId);
        if ("generating".equals(session.getStatus())) {
            throw BusinessException.conflict(ErrorCode.INTERVIEW_REPORT_GENERATING, "报告正在生成中");
        }
        if (!"failed".equals(session.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "当前状态无需重试");
        }
        session.setStatus("generating");
        session.setLastActivityAt(LocalDateTime.now(TimeUtil.SHANGHAI));
        sessionMapper.updateById(session);
        return new InterviewSubmitResponse("generating", "generating");
    }

    /**
     * 当前题完成后推进到下一题号；最后一题保持当前题号。
     */
    private void advanceToNext(InterviewSession session, InterviewQuestionRow row,
                               LocalDateTime now) {
        int nextIndex = Math.min(row.getSortOrder() + 1, TOTAL_QUESTIONS - 1);
        touch(session, now, nextIndex);
    }

    /**
     * 定位到第一个未完成题目：未作答，或追问生成中 / 失败。
     */
    private void normalizeProgress(InterviewSession session, List<InterviewQuestionRow> rows) {
        int firstIncomplete = -1;
        for (int i = 0; i < rows.size(); i++) {
            InterviewQuestionRow row = rows.get(i);
            if (row.getAnswerText() == null || row.getFollowUpQuestion() == null) {
                firstIncomplete = i;
                break;
            }
        }
        int target = firstIncomplete >= 0
                ? firstIncomplete : Math.max(0, Math.min(rows.size(), TOTAL_QUESTIONS) - 1);
        if (target != session.getCurrentIndex()) {
            session.setCurrentIndex(target);
            sessionMapper.updateById(session);
        }
    }

    private InterviewAnswerSubmitResponse answerResponse(InterviewSession session,
                                                         List<InterviewQuestionRow> rows,
                                                         InterviewQuestionRow row) {
        boolean canSubmit = viewAssembler.canSubmit(rows);
        int current = Math.max(0, Math.min(session.getCurrentIndex(), rows.size() - 1));
        InterviewQuestionRow next = canSubmit || rows.isEmpty() ? null : rows.get(current);
        return new InterviewAnswerSubmitResponse(
                String.valueOf(row.getSessionQuestionId()),
                row.getFollowUpQuestion(),
                viewAssembler.followUpStatus(row),
                next == null ? null : viewAssembler.toPublic(next),
                session.getCurrentIndex(),
                canSubmit);
    }

    private void touch(InterviewSession session, LocalDateTime now) {
        session.setLastActivityAt(now);
        sessionMapper.updateById(session);
    }

    private void touch(InterviewSession session, LocalDateTime now, int currentIndex) {
        session.setCurrentIndex(currentIndex);
        session.setLastActivityAt(now);
        sessionMapper.updateById(session);
    }

    private InterviewSession requireSession(Long studentId, Long sessionId) {
        InterviewSession session = sessionMapper.selectById(sessionId);
        if (session == null || !session.getStudentId().equals(studentId)) {
            throw BusinessException.notFound(ErrorCode.INTERVIEW_SESSION_NOT_FOUND, "面试不存在");
        }
        if ("in_progress".equals(session.getStatus()) && session.getExpiresAt() != null
                && !LocalDateTime.now(TimeUtil.SHANGHAI).isBefore(session.getExpiresAt())) {
            session.setStatus("expired");
            sessionMapper.updateById(session);
        }
        return session;
    }

    private void assertInProgress(InterviewSession session) {
        if ("expired".equals(session.getStatus())) {
            throw BusinessException.conflict(ErrorCode.INTERVIEW_SESSION_EXPIRED, "面试已过期");
        }
        if (SUBMITTED_STATUSES.contains(session.getStatus())) {
            throw BusinessException.conflict(ErrorCode.INTERVIEW_ALREADY_SUBMITTED, "面试已交卷");
        }
    }

    private InterviewQuestionRow findSlot(List<InterviewQuestionRow> rows, Long slotId) {
        return rows.stream()
                .filter(row -> row.getSessionQuestionId().equals(slotId))
                .findFirst()
                .orElseThrow(() -> BusinessException.notFound(ErrorCode.INTERVIEW_QUESTION_NOT_IN_SESSION,
                        "题目不在本场面试中"));
    }

    private String normalizeAnswerText(String text) {
        if (!StringUtils.hasText(text)) {
            throw BusinessException.unprocessable(ErrorCode.INTERVIEW_ANSWER_INVALID, "作答不能为空");
        }
        String trimmed = text.trim();
        if (trimmed.length() > MAX_ANSWER_LENGTH) {
            throw BusinessException.unprocessable(ErrorCode.INTERVIEW_ANSWER_INVALID,
                    "作答不能超过 " + MAX_ANSWER_LENGTH + " 字符");
        }
        return trimmed;
    }

    private String normalizeStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return null;
        }
        if (!STATUSES.contains(status)) {
            throw BusinessException.unprocessable(ErrorCode.INTERVIEW_ANSWER_INVALID, "面试状态不合法");
        }
        return status;
    }

    private InterviewSessionSummaryResponse toSummary(InterviewSessionSummaryRow row) {
        return new InterviewSessionSummaryResponse(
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

    private InterviewReportResponse parseSnapshot(InterviewReport report) {
        if (StringUtils.hasText(report.getSnapshot())) {
            try {
                return objectMapper.readValue(report.getSnapshot(), InterviewReportResponse.class);
            } catch (JsonProcessingException e) {
                log.warn("面试报告快照解析失败 sessionId={}", report.getSessionId(), e);
            }
        }
        return new InterviewReportResponse(
                String.valueOf(report.getId()),
                String.valueOf(report.getSessionId()),
                report.getReportNo(),
                null, null, null, null, null,
                report.getTotalScore(),
                report.getBasicScore(),
                report.getProjectScore(),
                report.getExpressionScore(),
                report.getStrengths(),
                report.getWeaknesses(),
                report.getSuggestions(),
                List.of(),
                null,
                TimeUtil.toOffset(report.getGeneratedAt()),
                report.getPromptVersion(),
                report.getModelName());
    }
}