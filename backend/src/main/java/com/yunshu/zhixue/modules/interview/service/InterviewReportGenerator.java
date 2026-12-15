package com.yunshu.zhixue.modules.interview.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.interview.dto.InterviewReportResponse;
import com.yunshu.zhixue.modules.interview.entity.InterviewAnswer;
import com.yunshu.zhixue.modules.interview.entity.InterviewReport;
import com.yunshu.zhixue.modules.interview.entity.InterviewSession;
import com.yunshu.zhixue.modules.interview.mapper.InterviewAnswerMapper;
import com.yunshu.zhixue.modules.interview.mapper.InterviewQueryMapper;
import com.yunshu.zhixue.modules.interview.mapper.InterviewReportMapper;
import com.yunshu.zhixue.modules.interview.mapper.InterviewSessionMapper;
import com.yunshu.zhixue.modules.interview.mapper.InterviewSessionQuestionMapper;
import com.yunshu.zhixue.modules.interview.mapper.row.InterviewDirectionRow;
import com.yunshu.zhixue.modules.interview.mapper.row.InterviewQuestionRow;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 面试报告异步生成。当前使用 {@link InterviewAiService} 的规则评分兜底。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewReportGenerator {

    private static final DateTimeFormatter REPORT_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final InterviewSessionMapper sessionMapper;
    private final InterviewSessionQuestionMapper sessionQuestionMapper;
    private final InterviewAnswerMapper answerMapper;
    private final InterviewReportMapper reportMapper;
    private final InterviewQueryMapper queryMapper;
    private final InterviewAiService aiService;
    private final ObjectMapper objectMapper;
    private final Set<Long> running = ConcurrentHashMap.newKeySet();

    @Async("interviewExecutor")
    public void generate(Long sessionId) {
        if (!running.add(sessionId)) {
            return;
        }
        try {
            InterviewSession session = sessionMapper.selectById(sessionId);
            if (session == null || !"generating".equals(session.getStatus())) {
                return;
            }
            doGenerate(session);
        } finally {
            running.remove(sessionId);
        }
    }

    private void doGenerate(InterviewSession session) {
        Long sessionId = session.getId();
        try {
            List<InterviewQuestionRow> rows = sessionQuestionMapper.selectSessionQuestions(sessionId);
            if (rows.size() < 5) {
                throw new IllegalStateException("面试题目不足 5 道");
            }

            List<InterviewAiService.ReportAnswerInput> inputs = new ArrayList<>();
            for (InterviewQuestionRow row : rows) {
                if (row.getAnswerText() == null) {
                    throw new IllegalStateException("存在未作答的题目");
                }
                if (row.getFollowUpQuestion() == null) {
                    throw new IllegalStateException("存在未完成的追问决策");
                }
                // 追问已作为独立题目槽参与评分，不再与主问题合并
                inputs.add(new InterviewAiService.ReportAnswerInput(
                        row.getQuestionText(), row.getReferenceAnswer(), row.getAnswerText(),
                        null, null));
            }

            InterviewDirectionRow direction = queryMapper.selectDirection(session.getDirectionId());
            InterviewAiService.ReportEvaluation evaluation = aiService.evaluateReport(
                    direction == null ? null : direction.getName(), session.getDifficulty(), inputs);
            if (evaluation.reviews().size() != rows.size()) {
                throw new IllegalStateException("报告逐题评分数量不匹配");
            }

            List<InterviewReportResponse.QuestionReview> reviews = new ArrayList<>();
            for (int i = 0; i < rows.size(); i++) {
                InterviewQuestionRow row = rows.get(i);
                InterviewAiService.AnswerEvaluation item = evaluation.reviews().get(i);
                if (row.getAnswerId() != null) {
                    InterviewAnswer update = new InterviewAnswer();
                    update.setId(row.getAnswerId());
                    update.setScore(item.score());
                    update.setComment(item.comment());
                    answerMapper.updateById(update);
                }
                reviews.add(new InterviewReportResponse.QuestionReview(
                        row.getQuestionText(),
                        row.getAnswerText(),
                        null,
                        null,
                        item.score(),
                        item.comment(),
                        row.getReferenceAnswer()));
            }

            LocalDateTime now = LocalDateTime.now(TimeUtil.SHANGHAI);
            String reportNo = "YS" + now.format(REPORT_DATE) + "-"
                    + String.format("%06d", sessionId);

            InterviewReportResponse response = new InterviewReportResponse(
                    null,
                    String.valueOf(sessionId),
                    reportNo,
                    String.valueOf(session.getDirectionId()),
                    direction == null ? null : direction.getName(),
                    session.getDifficulty(),
                    session.getPosition(),
                    session.getRound(),
                    evaluation.totalScore(),
                    evaluation.basicScore(),
                    evaluation.projectScore(),
                    evaluation.expressionScore(),
                    evaluation.strengths(),
                    evaluation.weaknesses(),
                    evaluation.suggestions(),
                    reviews,
                    TimeUtil.toOffset(session.getSubmittedAt()),
                    TimeUtil.toOffset(now),
                    evaluation.promptVersion(),
                    evaluation.modelName());

            InterviewReport existing = reportMapper.selectOne(new LambdaQueryWrapper<InterviewReport>()
                    .eq(InterviewReport::getSessionId, sessionId));
            InterviewReport report = existing == null ? new InterviewReport() : existing;
            report.setSessionId(sessionId);
            report.setReportNo(reportNo);
            report.setTotalScore(response.totalScore());
            report.setBasicScore(response.basicScore());
            report.setProjectScore(response.projectScore());
            report.setExpressionScore(response.expressionScore());
            report.setStrengths(response.strengths());
            report.setWeaknesses(response.weaknesses());
            report.setSuggestions(response.suggestions());
            report.setPromptVersion(evaluation.promptVersion());
            report.setModelName(evaluation.modelName());
            report.setGeneratedAt(now);
            report.setDownloadCount(existing == null || existing.getDownloadCount() == null
                    ? 0 : existing.getDownloadCount());
            // snapshot 为 NOT NULL：插入前先写入不含报告 ID 的版本，拿到自增 ID 后再补写。
            report.setSnapshot(objectMapper.writeValueAsString(response));
            if (existing == null) {
                reportMapper.insert(report);
            }
            InterviewReportResponse persisted = new InterviewReportResponse(
                    String.valueOf(report.getId()),
                    response.sessionId(),
                    response.reportNo(),
                    response.directionId(),
                    response.directionName(),
                    response.difficulty(),
                    response.position(),
                    response.round(),
                    response.totalScore(),
                    response.basicScore(),
                    response.projectScore(),
                    response.expressionScore(),
                    response.strengths(),
                    response.weaknesses(),
                    response.suggestions(),
                    response.questionReviews(),
                    response.submittedAt(),
                    response.generatedAt(),
                    response.promptVersion(),
                    response.modelName());
            report.setSnapshot(objectMapper.writeValueAsString(persisted));
            reportMapper.updateById(report);

            session.setStatus("completed");
            session.setLastActivityAt(now);
            sessionMapper.updateById(session);
        } catch (Exception ex) {
            log.error("面试报告生成失败 sessionId={}", sessionId, ex);
            session.setStatus("failed");
            sessionMapper.updateById(session);
        }
    }

    }