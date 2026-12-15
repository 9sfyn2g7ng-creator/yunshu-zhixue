package com.yunshu.zhixue.modules.practice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.practice.entity.PracticeAnswer;
import com.yunshu.zhixue.modules.practice.entity.PracticeSession;
import com.yunshu.zhixue.modules.practice.entity.WrongQuestion;
import com.yunshu.zhixue.modules.practice.mapper.PracticeAnswerMapper;
import com.yunshu.zhixue.modules.practice.mapper.PracticeSessionMapper;
import com.yunshu.zhixue.modules.practice.mapper.PracticeSessionQuestionMapper;
import com.yunshu.zhixue.modules.practice.mapper.WrongQuestionMapper;
import com.yunshu.zhixue.modules.practice.mapper.row.SessionQuestionRow;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 练习简答题异步判分。
 *
 * <p>提交时先完成客观题与规则兜底判分，再把简答题交给 {@link PracticeAiGradingService}；
 * 完成后清理结果快照，下一次查询结果时按最新判分重新生成。同一会话在同一实例内只允许一个任务。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PracticeGradingExecutor {

    private final PracticeSessionMapper sessionMapper;
    private final PracticeSessionQuestionMapper sessionQuestionMapper;
    private final PracticeAnswerMapper answerMapper;
    private final WrongQuestionMapper wrongQuestionMapper;
    private final PracticeAiGradingService aiGradingService;
    private final PracticeScoringService scoringService;
    private final Set<Long> running = ConcurrentHashMap.newKeySet();

    @Async("practiceGradingTaskExecutor")
    public void gradeAsync(Long sessionId) {
        if (!running.add(sessionId)) {
            return;
        }
        try {
            doGrade(sessionId);
        } finally {
            running.remove(sessionId);
        }
    }

    private void doGrade(Long sessionId) {
        PracticeSession session = sessionMapper.selectById(sessionId);
        if (session == null || !"submitted".equals(session.getStatus())
                || !"pending".equals(session.getGradingStatus())) {
            return;
        }
        try {
            List<SessionQuestionRow> rows = sessionQuestionMapper.selectSessionQuestions(sessionId);
            List<SessionQuestionRow> shortRows = rows.stream()
                    .filter(row -> "short".equals(row.getType()))
                    .toList();
            if (!shortRows.isEmpty()) {
                List<PracticeAiGradingService.ShortAnswerInput> inputs = shortRows.stream()
                        .map(row -> new PracticeAiGradingService.ShortAnswerInput(
                                row.getQuestionId(),
                                row.getStem(),
                                row.getAnswerJson(),
                                row.getScorePointsJson(),
                                answerText(row)))
                        .toList();
                Map<Long, PracticeScoringService.GradeResult> grades =
                        aiGradingService.gradeShortAnswers(inputs);
                LocalDateTime now = now();
                for (SessionQuestionRow row : shortRows) {
                    PracticeScoringService.GradeResult grade = grades.get(row.getQuestionId());
                    if (grade == null) {
                        continue;
                    }
                    persistAnswer(sessionId, row, grade, now);
                    row.setScore(grade.score());
                    row.setIsCorrect(grade.correct());
                    row.setScorePointHitsJson(scoringService.writeJson(grade.scorePointHits()));
                    row.setAiComment(grade.comment());
                    row.setJudgedAt(now);
                }
                syncWrongBook(session.getStudentId(), rows, now);
            }
            finish(sessionId, "completed");
        } catch (Exception ex) {
            log.error("练习简答判分失败 sessionId={}", sessionId, ex);
            finish(sessionId, "failed");
        }
    }

    private String answerText(SessionQuestionRow row) {
        JsonNode value = scoringService.readJson(row.getAnswerValueJson());
        return value.isTextual() ? value.asText() : "";
    }

    private void persistAnswer(Long sessionId, SessionQuestionRow row,
                               PracticeScoringService.GradeResult grade, LocalDateTime now) {
        if (row.getAnswerId() == null) {
            answerMapper.upsertAnswer(sessionId, row.getQuestionId(), row.getAnswerValueJson());
            PracticeAnswer created = answerMapper.selectOne(new LambdaQueryWrapper<PracticeAnswer>()
                    .eq(PracticeAnswer::getSessionId, sessionId)
                    .eq(PracticeAnswer::getQuestionId, row.getQuestionId()));
            row.setAnswerId(created == null ? null : created.getId());
        }
        if (row.getAnswerId() == null) {
            return;
        }
        PracticeAnswer answer = new PracticeAnswer();
        answer.setId(row.getAnswerId());
        answer.setScore(grade.score());
        answer.setIsCorrect(grade.correct());
        answer.setScorePointHitsJson(scoringService.writeJson(grade.scorePointHits()));
        answer.setAiComment(grade.comment());
        answer.setJudgedAt(now);
        answerMapper.updateById(answer);
    }

    /**
     * AI 判分可能改变简答题对错，需要按最终结果重新同步错题本。
     */
    private void syncWrongBook(Long studentId, List<SessionQuestionRow> rows, LocalDateTime now) {
        for (SessionQuestionRow row : rows) {
            if (Boolean.TRUE.equals(row.getIsCorrect())) {
                wrongQuestionMapper.delete(new LambdaQueryWrapper<WrongQuestion>()
                        .eq(WrongQuestion::getStudentId, studentId)
                        .eq(WrongQuestion::getQuestionId, row.getQuestionId()));
            } else {
                wrongQuestionMapper.upsert(studentId, row.getQuestionId(), now);
            }
        }
    }

    private void finish(Long sessionId, String gradingStatus) {
        sessionMapper.update(null, new LambdaUpdateWrapper<PracticeSession>()
                .eq(PracticeSession::getId, sessionId)
                .set(PracticeSession::getGradingStatus, gradingStatus)
                .setSql("result_snapshot = NULL"));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(TimeUtil.SHANGHAI);
    }
}