package com.yunshu.zhixue.modules.practice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.learning.service.StudentStudyActivityService;
import com.yunshu.zhixue.modules.practice.dto.PracticeAnswerDraft;
import com.yunshu.zhixue.modules.practice.dto.PracticeQuestionPublic;
import com.yunshu.zhixue.modules.practice.dto.PracticeResultResponse;
import com.yunshu.zhixue.modules.practice.dto.PracticeSessionSummaryResponse;
import com.yunshu.zhixue.modules.practice.dto.PracticeSessionView;
import com.yunshu.zhixue.modules.practice.dto.PracticeSubmitResponse;
import com.yunshu.zhixue.modules.practice.dto.PracticeTimerResponse;
import com.yunshu.zhixue.modules.practice.dto.SaveAnswerRequest;
import com.yunshu.zhixue.modules.practice.dto.SaveAnswerResponse;
import com.yunshu.zhixue.modules.practice.dto.SavePracticeAnswersRequest;
import com.yunshu.zhixue.modules.practice.dto.SavePracticeAnswersResponse;
import com.yunshu.zhixue.modules.practice.entity.PracticeAnswer;
import com.yunshu.zhixue.modules.practice.entity.PracticeSession;
import com.yunshu.zhixue.modules.practice.mapper.PracticeAnswerMapper;
import com.yunshu.zhixue.modules.practice.mapper.PracticeSessionMapper;
import com.yunshu.zhixue.modules.practice.mapper.PracticeSessionQuestionMapper;
import com.yunshu.zhixue.modules.practice.mapper.WrongQuestionMapper;
import com.yunshu.zhixue.modules.practice.mapper.row.PracticeSessionSummaryRow;
import com.yunshu.zhixue.modules.practice.mapper.row.SessionQuestionRow;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 练习会话：恢复、作答、计时、提交与结果。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PracticeSessionService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;
    private static final Set<String> STATUSES = Set.of("in_progress", "submitted", "expired");
    private static final Set<String> MODES = Set.of("stage", "course", "wrong", "exam", "all");
    private static final Set<String> SORTS = Set.of("recent", "result_desc", "result_asc");
    private static final Set<Integer> QUESTION_COUNTS = Set.of(10, 20, 30);
    private static final List<String> TYPE_ORDER = List.of("judgment", "single", "multiple", "short");

    private final PracticeSessionMapper sessionMapper;
    private final PracticeSessionQuestionMapper sessionQuestionMapper;
    private final PracticeAnswerMapper answerMapper;
    private final WrongQuestionMapper wrongQuestionMapper;
    private final PracticeScoringService scoringService;
    private final PracticeSessionViewAssembler viewAssembler;
    private final PracticeGradingExecutor gradingExecutor;
    private final StudentStudyActivityService activityService;
    private final ObjectMapper objectMapper;

    public PageResult<PracticeSessionSummaryResponse> list(Long studentId, String status, String mode,
                                                           Long directionId, Long stageId, Long courseId,
                                                           Integer questionCount, LocalDate startDate,
                                                           LocalDate endDate, String sort,
                                                           Integer page, Integer pageSize) {
        int targetPage = page == null || page < 1 ? 1 : page;
        int targetSize = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE
                : Math.min(pageSize, MAX_PAGE_SIZE);
        String normalizedStatus = normalizeFilter(status, STATUSES, "练习状态");
        String normalizedMode = normalizeFilter(mode, MODES, "练习模式");
        String normalizedSort = StringUtils.hasText(sort) ? sort : "recent";
        if (!SORTS.contains(normalizedSort)) {
            throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR, "排序方式不合法");
        }
        if (questionCount != null && !QUESTION_COUNTS.contains(questionCount)) {
            throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR, "题量筛选不合法");
        }
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR, "开始日期不能晚于结束日期");
        }
        LocalDateTime startAt = startDate == null ? null : startDate.atStartOfDay();
        LocalDateTime endAtExclusive = endDate == null ? null : endDate.plusDays(1).atStartOfDay();

        long total = sessionMapper.countSummaries(studentId, normalizedStatus, normalizedMode,
                directionId, stageId, courseId, questionCount, startAt, endAtExclusive);
        List<PracticeSessionSummaryRow> rows = sessionMapper.selectSummaries(studentId,
                normalizedStatus, normalizedMode, directionId, stageId, courseId, questionCount,
                startAt, endAtExclusive, normalizedSort,
                (long) (targetPage - 1) * targetSize, targetSize);
        List<PracticeSessionSummaryResponse> items = rows.stream().map(this::toSummary).toList();
        return PageResult.of(items, total, targetPage, targetSize);
    }

    @Transactional
    public PracticeSessionView get(Long studentId, Long sessionId) {
        PracticeSession session = requireSession(studentId, sessionId);
        refreshState(session);
        return viewAssembler.toView(session);
    }

    @Transactional
    public SaveAnswerResponse saveAnswer(Long studentId, Long sessionId, Long questionId,
                                         SaveAnswerRequest request) {
        PracticeSession session = requireSession(studentId, sessionId);
        refreshState(session);
        assertInProgress(session);

        List<SessionQuestionRow> rows = sessionQuestionMapper.selectSessionQuestions(sessionId);
        SessionQuestionRow row = rows.stream()
                .filter(item -> item.getQuestionId().equals(questionId))
                .findFirst()
                .orElseThrow(() -> BusinessException.notFound(ErrorCode.PRACTICE_QUESTION_NOT_IN_SESSION,
                        "题目不在本会话中"));

        JsonNode normalized = scoringService.normalizeAnswer(row.getType(), row.getOptionsJson(),
                request.answerValue());
        String answerJson = normalized == null ? null : scoringService.writeJson(normalized);
        answerMapper.upsertAnswer(sessionId, questionId, answerJson);

        LocalDateTime now = now();
        if (request.currentIndex() != null) {
            validateCurrentIndex(request.currentIndex(), session.getQuestionCount());
            session.setCurrentIndex(request.currentIndex());
        }
        session.setLastActivityAt(now);
        if (!"exam".equals(session.getMode())) {
            session.setExpiresAt(now.plusDays(7));
        }
        sessionMapper.updateById(session);

        JsonNode feedback = null;
        if ("wrong".equals(session.getMode()) && normalized != null) {
            PracticeScoringService.GradeResult grade = scoringService.grade(row.getType(),
                    row.getAnswerJson(), row.getScorePointsJson(), normalized);
            PracticeAnswer answer = answerMapper.selectOne(new LambdaQueryWrapper<PracticeAnswer>()
                    .eq(PracticeAnswer::getSessionId, sessionId)
                    .eq(PracticeAnswer::getQuestionId, questionId));
            if (answer != null) {
                answer.setScore(grade.score());
                answer.setIsCorrect(grade.correct());
                answer.setScorePointHitsJson(scoringService.writeJson(grade.scorePointHits()));
                answer.setAiComment(grade.comment());
                answer.setJudgedAt(now);
                answerMapper.updateById(answer);
            }
            syncWrongBook(studentId, questionId, grade.correct(), now);
            row.setScore(grade.score());
            row.setIsCorrect(grade.correct());
            row.setScorePointHitsJson(scoringService.writeJson(grade.scorePointHits()));
            row.setAiComment(grade.comment());
            row.setJudgedAt(now);
            feedback = viewAssembler.feedback(row);
        }

        return new SaveAnswerResponse(String.valueOf(questionId),
                normalized, TimeUtil.toOffset(now), feedback);
    }

    /**
     * 手动保存本轮全部已作答题目。只保存有内容的作答，空作答不落库。
     */
    @Transactional
    public SavePracticeAnswersResponse saveAnswers(Long studentId, Long sessionId,
                                                   SavePracticeAnswersRequest request) {
        PracticeSession session = requireSession(studentId, sessionId);
        refreshState(session);
        assertInProgress(session);
        if (request.answers() == null || request.answers().isEmpty()) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_ANSWER_INVALID,
                    "还没有可保存的作答");
        }

        List<SessionQuestionRow> rows = sessionQuestionMapper.selectSessionQuestions(sessionId);
        int saved = 0;
        LocalDateTime now = now();
        for (SavePracticeAnswersRequest.AnswerItem item : request.answers()) {
            if (item.questionId() == null) {
                throw BusinessException.unprocessable(ErrorCode.PRACTICE_ANSWER_INVALID,
                        "作答缺少题目 ID");
            }
            SessionQuestionRow row = rows.stream()
                    .filter(candidate -> candidate.getQuestionId().equals(item.questionId()))
                    .findFirst()
                    .orElseThrow(() -> BusinessException.notFound(
                            ErrorCode.PRACTICE_QUESTION_NOT_IN_SESSION, "题目不在本会话中"));
            JsonNode normalized = scoringService.normalizeAnswer(row.getType(), row.getOptionsJson(),
                    item.answerValue());
            if (normalized == null) {
                continue;
            }
            answerMapper.upsertAnswer(sessionId, row.getQuestionId(),
                    scoringService.writeJson(normalized));
            saved++;
        }
        if (saved == 0) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_ANSWER_INVALID,
                    "还没有可保存的作答");
        }

        if (request.currentIndex() != null) {
            validateCurrentIndex(request.currentIndex(), session.getQuestionCount());
            session.setCurrentIndex(request.currentIndex());
        }
        session.setLastActivityAt(now);
        if (!"exam".equals(session.getMode())) {
            session.setExpiresAt(now.plusDays(7));
        }
        sessionMapper.updateById(session);
        return new SavePracticeAnswersResponse(saved, TimeUtil.toOffset(now));
    }

    /**
     * 退出答题页时调用：本轮没有任何已保存作答则删除会话，避免练习历史出现空记录。
     */
    @Transactional
    public void discardIfEmpty(Long studentId, Long sessionId) {
        PracticeSession session = requireSession(studentId, sessionId);
        if (!"in_progress".equals(session.getStatus())) {
            return;
        }
        Long answered = answerMapper.selectCount(new LambdaQueryWrapper<PracticeAnswer>()
                .eq(PracticeAnswer::getSessionId, sessionId)
                .isNotNull(PracticeAnswer::getAnswerValueJson));
        if (answered != null && answered > 0) {
            return;
        }
        answerMapper.delete(new LambdaQueryWrapper<PracticeAnswer>()
                .eq(PracticeAnswer::getSessionId, sessionId));
        sessionQuestionMapper.delete(new LambdaQueryWrapper<com.yunshu.zhixue.modules.practice.entity.PracticeSessionQuestion>()
                .eq(com.yunshu.zhixue.modules.practice.entity.PracticeSessionQuestion::getSessionId, sessionId));
        sessionMapper.deleteById(sessionId);
    }

    @Transactional
    public PracticeTimerResponse resumeTimer(Long studentId, Long sessionId) {
        PracticeSession session = requireSession(studentId, sessionId);
        refreshState(session);
        assertInProgress(session);
        LocalDateTime now = now();
        if ("exam".equals(session.getMode())) {
            return timerResponse(session, now);
        }
        if (!"running".equals(session.getTimerState()) || session.getLastResumedAt() == null) {
            session.setTimerState("running");
            session.setLastResumedAt(now);
            session.setLastActivityAt(now);
            session.setExpiresAt(now.plusDays(7));
            sessionMapper.updateById(session);
        }
        return timerResponse(session, now);
    }

    @Transactional
    public PracticeTimerResponse pauseTimer(Long studentId, Long sessionId) {
        PracticeSession session = requireSession(studentId, sessionId);
        refreshState(session);
        assertInProgress(session);
        LocalDateTime now = now();
        if ("exam".equals(session.getMode())) {
            return timerResponse(session, now);
        }
        settleElapsed(session, now);
        session.setLastActivityAt(now);
        session.setExpiresAt(now.plusDays(7));
        sessionMapper.updateById(session);
        return timerResponse(session, now);
    }

    @Transactional
    public PracticeSubmitResponse submit(Long studentId, Long sessionId) {
        PracticeSession session = requireSession(studentId, sessionId);
        refreshState(session);
        if ("submitted".equals(session.getStatus())) {
            return submitResponse(session);
        }
        if ("expired".equals(session.getStatus())) {
            throw BusinessException.conflict(ErrorCode.PRACTICE_SESSION_EXPIRED, "练习已过期，请重新开始");
        }
        submitInternal(session);
        activityService.recordToday(studentId);
        return submitResponse(session);
    }

    @Transactional
    public PracticeResultResponse result(Long studentId, Long sessionId) {
        PracticeSession session = requireSession(studentId, sessionId);
        refreshState(session);
        if ("expired".equals(session.getStatus())) {
            throw BusinessException.conflict(ErrorCode.PRACTICE_SESSION_EXPIRED, "练习已过期，请重新开始");
        }
        if (!"submitted".equals(session.getStatus())) {
            throw BusinessException.conflict(ErrorCode.PRACTICE_NOT_SUBMITTED, "练习尚未提交");
        }
        if (StringUtils.hasText(session.getResultSnapshot())) {
            try {
                PracticeResultResponse snapshot = objectMapper.readValue(
                        session.getResultSnapshot(), PracticeResultResponse.class);
                // 判分中的快照只用于即时展示，不缓存；避免异步判分完成后读到旧结果。
                if (!"pending".equals(snapshot.gradingStatus())) {
                    return snapshot;
                }
            } catch (JsonProcessingException e) {
                log.warn("练习结果快照解析失败，将按作答重新生成 sessionId={}", sessionId, e);
            }
        }
        PracticeResultResponse fresh = buildResult(session,
                sessionQuestionMapper.selectSessionQuestions(sessionId));
        if (!"pending".equals(session.getGradingStatus())) {
            persistSnapshot(session, fresh);
        }
        return fresh;
    }

    @Transactional
    public PracticeSubmitResponse retryGrading(Long studentId, Long sessionId) {
        PracticeSession session = requireSession(studentId, sessionId);
        refreshState(session);
        if (!"submitted".equals(session.getStatus())) {
            throw BusinessException.conflict(ErrorCode.PRACTICE_NOT_SUBMITTED, "练习尚未提交");
        }
        if (!"failed".equals(session.getGradingStatus())) {
            throw BusinessException.conflict(ErrorCode.PRACTICE_GRADING_STATE_INVALID,
                    "当前判分状态不可重试");
        }
        sessionMapper.update(null, new LambdaUpdateWrapper<PracticeSession>()
                .eq(PracticeSession::getId, sessionId)
                .eq(PracticeSession::getStatus, "submitted")
                .set(PracticeSession::getGradingStatus, "pending")
                .setSql("result_snapshot = NULL"));
        session.setGradingStatus("pending");
        session.setResultSnapshot(null);
        scheduleGrading(sessionId);
        return submitResponse(session);
    }

    /**
     * 题目状态懒刷新：7 天无活动过期；模考到点自动交卷。
     */
    private void refreshState(PracticeSession session) {
        if (!"in_progress".equals(session.getStatus())) {
            return;
        }
        LocalDateTime now = now();
        if ("exam".equals(session.getMode())
                && session.getDeadlineAt() != null
                && !now.isBefore(session.getDeadlineAt())) {
            submitInternal(session);
            return;
        }
        if (session.getExpiresAt() != null && !now.isBefore(session.getExpiresAt())) {
            settleElapsed(session, now);
            session.setStatus("expired");
            session.setLastActivityAt(now);
            sessionMapper.updateById(session);
        }
    }

    private void submitInternal(PracticeSession session) {
        LocalDateTime now = now();
        settleElapsed(session, now);
        List<SessionQuestionRow> rows = sessionQuestionMapper.selectSessionQuestions(session.getId());
        boolean hasShort = rows.stream().anyMatch(row -> "short".equals(row.getType()));
        // 含有效简答作答时统一走异步判分；AI 未启用或调用失败时由执行器回退规则判分。
        boolean asyncGrading = hasShort && rows.stream().anyMatch(this::hasGradableShortAnswer);

        // 先完成客观题与规则兜底判分；含有效简答作答时再交给异步任务重判。
        gradeRows(session, rows, now);

        session.setStatus("submitted");
        session.setSubmittedAt(now);
        session.setGradingStatus(asyncGrading ? "pending" : (hasShort ? "completed" : "none"));
        session.setTimerState("paused");
        session.setLastResumedAt(null);
        session.setLastActivityAt(now);

        List<SessionQuestionRow> refreshed = sessionQuestionMapper.selectSessionQuestions(session.getId());
        PracticeResultResponse result = buildResult(session, refreshed);
        try {
            session.setResultSnapshot(objectMapper.writeValueAsString(result));
        } catch (JsonProcessingException e) {
            log.warn("练习结果快照写入失败 sessionId={}", session.getId(), e);
        }
        sessionMapper.updateById(session);
        syncWrongBook(session);
        if (asyncGrading) {
            scheduleGrading(session.getId());
        }
    }

    private boolean hasGradableShortAnswer(SessionQuestionRow row) {
        return "short".equals(row.getType())
                && !scoringService.isUnanswered(scoringService.readJson(row.getAnswerValueJson()));
    }

    /**
     * 等提交事务提交后再触发异步判分，避免异步线程读不到尚未提交的作答与状态。
     */
    private void scheduleGrading(Long sessionId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    gradingExecutor.gradeAsync(sessionId);
                }
            });
        } else {
            gradingExecutor.gradeAsync(sessionId);
        }
    }

    private void gradeRows(PracticeSession session, List<SessionQuestionRow> rows, LocalDateTime now) {
        for (SessionQuestionRow row : rows) {
            JsonNode value = scoringService.readJson(row.getAnswerValueJson());
            PracticeScoringService.GradeResult grade = scoringService.grade(row.getType(),
                    row.getAnswerJson(), row.getScorePointsJson(), value);
            if (row.getAnswerId() == null) {
                answerMapper.upsertAnswer(session.getId(), row.getQuestionId(),
                        scoringService.writeJson(value));
                PracticeAnswer created = answerMapper.selectOne(new LambdaQueryWrapper<PracticeAnswer>()
                        .eq(PracticeAnswer::getSessionId, session.getId())
                        .eq(PracticeAnswer::getQuestionId, row.getQuestionId()));
                row.setAnswerId(created == null ? null : created.getId());
            }
            PracticeAnswer answer = new PracticeAnswer();
            answer.setId(row.getAnswerId());
            answer.setScore(grade.score());
            answer.setIsCorrect(grade.correct());
            answer.setScorePointHitsJson(scoringService.writeJson(grade.scorePointHits()));
            answer.setAiComment(grade.comment());
            answer.setJudgedAt(now);
            if (row.getAnswerId() != null) {
                answerMapper.updateById(answer);
            }
            row.setScore(grade.score());
            row.setIsCorrect(grade.correct());
            row.setScorePointHitsJson(scoringService.writeJson(grade.scorePointHits()));
            row.setAiComment(grade.comment());
            row.setJudgedAt(now);
        }
    }

    private void syncWrongBook(PracticeSession session) {
        LocalDateTime now = now();
        for (SessionQuestionRow row : sessionQuestionMapper.selectSessionQuestions(session.getId())) {
            syncWrongBook(session.getStudentId(), row.getQuestionId(), row.getIsCorrect(), now);
        }
    }

    private void syncWrongBook(Long studentId, Long questionId, Boolean correct, LocalDateTime now) {
        if (Boolean.TRUE.equals(correct)) {
            wrongQuestionMapper.delete(new LambdaQueryWrapper<com.yunshu.zhixue.modules.practice.entity.WrongQuestion>()
                    .eq(com.yunshu.zhixue.modules.practice.entity.WrongQuestion::getStudentId, studentId)
                    .eq(com.yunshu.zhixue.modules.practice.entity.WrongQuestion::getQuestionId, questionId));
        } else {
            wrongQuestionMapper.upsert(studentId, questionId, now);
        }
    }

    private PracticeResultResponse buildResult(PracticeSession session, List<SessionQuestionRow> rows) {
        List<PracticeResultResponse.ReviewItem> review = new ArrayList<>();
        Map<String, int[]> byType = new LinkedHashMap<>();
        TYPE_ORDER.forEach(type -> byType.put(type, new int[2]));

        int correctCount = 0;
        BigDecimal scoreSum = BigDecimal.ZERO;
        BigDecimal maxSum = BigDecimal.ZERO;
        for (SessionQuestionRow row : rows) {
            boolean correct = Boolean.TRUE.equals(row.getIsCorrect());
            if (correct) {
                correctCount++;
            }
            int[] stat = byType.computeIfAbsent(row.getType(), key -> new int[2]);
            stat[0]++;
            if (correct) {
                stat[1]++;
            }
            BigDecimal score = row.getScore() == null ? BigDecimal.ZERO : row.getScore();
            BigDecimal max = row.getMaxScore() == null ? BigDecimal.ONE : row.getMaxScore();
            scoreSum = scoreSum.add(score);
            maxSum = maxSum.add(max);

            JsonNode options = scoringService.readJson(row.getOptionsJson());
            review.add(new PracticeResultResponse.ReviewItem(
                    new PracticeResultResponse.ReviewQuestion(
                            String.valueOf(row.getQuestionId()),
                            String.valueOf(row.getCourseId()),
                            row.getType(),
                            row.getStem(),
                            options.isNull() ? null : options,
                            row.getDifficulty(),
                            scoringService.readJson(row.getAnswerJson()),
                            row.getExplanation(),
                            scoringService.readJson(row.getScorePointsJson())),
                    scoringService.readJson(row.getAnswerValueJson()),
                    row.getScore(),
                    row.getMaxScore() == null ? BigDecimal.ONE : row.getMaxScore(),
                    row.getIsCorrect(),
                    scoringService.readJson(row.getScorePointHitsJson()),
                    row.getAiComment(),
                    TimeUtil.toOffset(row.getJudgedAt())));
        }

        int questionCount = session.getQuestionCount();
        int accuracy = percent(correctCount, questionCount);
        Integer score = "exam".equals(session.getMode())
                ? scoreSum.multiply(BigDecimal.valueOf(100))
                .divide(maxSum.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ONE : maxSum, 0,
                        RoundingMode.HALF_UP)
                .intValue()
                : null;
        List<PracticeResultResponse.TypeStat> stats = TYPE_ORDER.stream()
                .map(type -> {
                    int[] stat = byType.getOrDefault(type, new int[2]);
                    return new PracticeResultResponse.TypeStat(type, stat[0], stat[1],
                            percent(stat[1], stat[0]));
                })
                .filter(stat -> stat.total() > 0)
                .toList();

        return new PracticeResultResponse(
                String.valueOf(session.getId()),
                session.getMode(),
                session.getStatus(),
                session.getGradingStatus(),
                questionCount,
                correctCount,
                accuracy,
                score,
                "exam".equals(session.getMode()) ? 100 : questionCount,
                stats,
                review,
                TimeUtil.toOffset(session.getSubmittedAt()),
                "failed".equals(session.getGradingStatus()) ? "简答题判分失败，请重试" : null,
                session.getElapsedMs() == null ? 0L : session.getElapsedMs());
    }

    private void persistSnapshot(PracticeSession session, PracticeResultResponse result) {
        try {
            String snapshot = objectMapper.writeValueAsString(result);
            // 只更新快照，且判分状态未变化时才写入，避免覆盖异步判分刚完成的状态。
            sessionMapper.update(null, new LambdaUpdateWrapper<PracticeSession>()
                    .eq(PracticeSession::getId, session.getId())
                    .eq(PracticeSession::getGradingStatus, session.getGradingStatus())
                    .set(PracticeSession::getResultSnapshot, snapshot));
            session.setResultSnapshot(snapshot);
        } catch (JsonProcessingException e) {
            log.warn("练习结果快照写入失败 sessionId={}", session.getId(), e);
        }
    }

    private PracticeSession requireSession(Long studentId, Long sessionId) {
        PracticeSession session = sessionMapper.selectById(sessionId);
        if (session == null || !session.getStudentId().equals(studentId)) {
            throw BusinessException.notFound(ErrorCode.PRACTICE_SESSION_NOT_FOUND, "练习不存在");
        }
        return session;
    }

    private void assertInProgress(PracticeSession session) {
        if ("submitted".equals(session.getStatus())) {
            throw BusinessException.conflict(ErrorCode.PRACTICE_ALREADY_SUBMITTED, "练习已提交，不可修改");
        }
        if ("expired".equals(session.getStatus())) {
            throw BusinessException.conflict(ErrorCode.PRACTICE_SESSION_EXPIRED, "练习已过期，请重新开始");
        }
    }

    private void settleElapsed(PracticeSession session, LocalDateTime now) {
        long elapsed = session.getElapsedMs() == null ? 0L : session.getElapsedMs();
        if ("running".equals(session.getTimerState()) && session.getLastResumedAt() != null) {
            elapsed += Math.max(0L, Duration.between(session.getLastResumedAt(), now).toMillis());
        }
        session.setElapsedMs(elapsed);
        session.setTimerState("paused");
        session.setLastResumedAt(null);
    }

    private PracticeTimerResponse timerResponse(PracticeSession session, LocalDateTime now) {
        long elapsed = viewAssembler.effectiveElapsedMs(session, now);
        return new PracticeTimerResponse(
                session.getTimerState(),
                elapsed,
                TimeUtil.toOffset(session.getLastResumedAt()),
                TimeUtil.toOffset(session.getExpiresAt()),
                TimeUtil.toOffset(now));
    }

    private PracticeSubmitResponse submitResponse(PracticeSession session) {
        return new PracticeSubmitResponse(
                String.valueOf(session.getId()),
                session.getStatus(),
                session.getGradingStatus(),
                TimeUtil.toOffset(session.getSubmittedAt()));
    }

    private PracticeSessionSummaryResponse toSummary(PracticeSessionSummaryRow row) {
        Integer score = null;
        int total = row.getQuestionCount() == null ? 0 : row.getQuestionCount();
        if ("submitted".equals(row.getStatus())) {
            if ("exam".equals(row.getMode())) {
                BigDecimal max = row.getMaxSum() == null ? BigDecimal.ZERO : row.getMaxSum();
                BigDecimal sum = row.getScoreSum() == null ? BigDecimal.ZERO : row.getScoreSum();
                score = max.compareTo(BigDecimal.ZERO) == 0 ? 0
                        : sum.multiply(BigDecimal.valueOf(100))
                        .divide(max, 0, RoundingMode.HALF_UP).intValue();
                total = 100;
            }
        }
        int correct = row.getCorrectCount() == null ? 0 : (int) (long) row.getCorrectCount();
        PracticeSessionSummaryResponse.ResultSummary summary = "submitted".equals(row.getStatus())
                ? new PracticeSessionSummaryResponse.ResultSummary(correct,
                percent(correct, row.getQuestionCount() == null ? 0 : row.getQuestionCount()),
                score, total)
                : null;
        return new PracticeSessionSummaryResponse(
                String.valueOf(row.getId()),
                row.getMode(),
                row.getTitle(),
                row.getQuestionCount() == null ? 0 : row.getQuestionCount(),
                row.getStatus(),
                row.getGradingStatus(),
                row.getElapsedMs() == null ? 0L : row.getElapsedMs(),
                TimeUtil.toOffset(row.getSubmittedAt()),
                TimeUtil.toOffset(row.getCreatedAt()),
                TimeUtil.toOffset(row.getLastActivityAt()),
                summary);
    }

    private String normalizeFilter(String value, Set<String> allowed, String label) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        if (!allowed.contains(value)) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_SCOPE_INVALID, label + "不合法");
        }
        return value;
    }

    private void validateCurrentIndex(int index, int questionCount) {
        if (index < 0 || index >= questionCount) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_ANSWER_INVALID, "当前题号不合法");
        }
    }

    private int percent(int numerator, int denominator) {
        if (denominator <= 0) {
            return 0;
        }
        return BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 0, RoundingMode.HALF_UP).intValue();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(TimeUtil.SHANGHAI);
    }
}