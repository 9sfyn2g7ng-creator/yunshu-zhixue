package com.yunshu.zhixue.modules.practice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.practice.dto.PracticeAnswerDraft;
import com.yunshu.zhixue.modules.practice.dto.PracticeQuestionPublic;
import com.yunshu.zhixue.modules.practice.dto.PracticeSessionView;
import com.yunshu.zhixue.modules.practice.entity.PracticeSession;
import com.yunshu.zhixue.modules.practice.mapper.PracticeSessionQuestionMapper;
import com.yunshu.zhixue.modules.practice.mapper.row.SessionQuestionRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 练习会话视图组装：答题中不暴露答案 / 解析 / 得分点。
 */
@Service
@RequiredArgsConstructor
public class PracticeSessionViewAssembler {

    private final PracticeSessionQuestionMapper sessionQuestionMapper;
    private final PracticeScoringService scoringService;
    private final ObjectMapper objectMapper;

    public PracticeSessionView toView(PracticeSession session) {
        return toView(session, sessionQuestionMapper.selectSessionQuestions(session.getId()));
    }

    public PracticeSessionView toView(PracticeSession session, List<SessionQuestionRow> rows) {
        List<PracticeQuestionPublic> questions = rows.stream()
                .map(this::toQuestion)
                .toList();
        List<PracticeAnswerDraft> answers = rows.stream()
                .filter(row -> row.getAnswerValueJson() != null)
                .map(row -> new PracticeAnswerDraft(
                        String.valueOf(row.getQuestionId()),
                        scoringService.readJson(row.getAnswerValueJson()),
                        TimeUtil.toOffset(row.getAnswerSavedAt()),
                        "wrong".equals(session.getMode()) && row.getJudgedAt() != null
                                ? feedback(row) : null))
                .toList();

        return new PracticeSessionView(
                String.valueOf(session.getId()),
                session.getMode(),
                session.getStageId() == null ? null : String.valueOf(session.getStageId()),
                session.getCourseId() == null ? null : String.valueOf(session.getCourseId()),
                session.getTitle(),
                session.getOrderType(),
                session.getQuestionCount(),
                session.getCurrentIndex(),
                effectiveElapsedMs(session, LocalDateTime.now(TimeUtil.SHANGHAI)),
                session.getTimerState(),
                session.getStatus(),
                session.getGradingStatus(),
                TimeUtil.toOffset(session.getSubmittedAt()),
                TimeUtil.toOffset(session.getDeadlineAt()),
                TimeUtil.toOffset(session.getExpiresAt()),
                TimeUtil.toOffset(session.getLastActivityAt()),
                questions,
                answers);
    }

    private PracticeQuestionPublic toQuestion(SessionQuestionRow row) {
        JsonNode options = scoringService.readJson(row.getOptionsJson());
        return new PracticeQuestionPublic(
                String.valueOf(row.getQuestionId()),
                String.valueOf(row.getCourseId()),
                row.getType(),
                row.getStem(),
                options.isNull() ? null : options,
                row.getDifficulty());
    }

    /**
     * 练习计时以服务端为准；运行中返回“已累计 + 本次运行时长”。
     */
    public long effectiveElapsedMs(PracticeSession session, LocalDateTime now) {
        long elapsed = session.getElapsedMs() == null ? 0L : session.getElapsedMs();
        if ("running".equals(session.getTimerState()) && session.getLastResumedAt() != null) {
            long running = Duration.between(session.getLastResumedAt(), now).toMillis();
            elapsed += Math.max(0L, running);
        }
        return Math.max(0L, elapsed);
    }

    public JsonNode feedback(SessionQuestionRow row) {
        ObjectNode feedback = objectMapper.createObjectNode();
        feedback.put("is_correct", Boolean.TRUE.equals(row.getIsCorrect()));
        feedback.put("score", row.getScore() == null ? BigDecimal.ZERO : row.getScore());
        feedback.put("max_score", row.getMaxScore() == null ? BigDecimal.ONE : row.getMaxScore());
        feedback.put("correct_answer",
                scoringService.displayAnswer(row.getType(), row.getOptionsJson(), row.getAnswerJson()));
        feedback.put("explanation", row.getExplanation());
        feedback.set("score_points", scoringService.readJson(row.getScorePointsJson()));
        feedback.set("score_point_hits", scoringService.readJson(row.getScorePointHitsJson()));
        feedback.put("ai_comment", row.getAiComment());
        return feedback;
    }
}