package com.yunshu.zhixue.modules.interview.service;

import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.interview.dto.InterviewAnswerDraft;
import com.yunshu.zhixue.modules.interview.dto.InterviewQuestionPublic;
import com.yunshu.zhixue.modules.interview.dto.InterviewSessionView;
import com.yunshu.zhixue.modules.interview.entity.InterviewSession;
import com.yunshu.zhixue.modules.interview.mapper.InterviewSessionQuestionMapper;
import com.yunshu.zhixue.modules.interview.mapper.row.InterviewQuestionRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InterviewSessionViewAssembler {

    private final InterviewSessionQuestionMapper sessionQuestionMapper;

    public InterviewSessionView toView(InterviewSession session) {
        return toView(session, sessionQuestionMapper.selectSessionQuestions(session.getId()));
    }

    public InterviewSessionView toView(InterviewSession session, List<InterviewQuestionRow> rows) {
        List<InterviewQuestionPublic> questions = rows.stream().map(this::toPublic).toList();
        List<InterviewAnswerDraft> answers = rows.stream()
                .filter(row -> row.getAnswerText() != null)
                .map(row -> new InterviewAnswerDraft(
                        String.valueOf(row.getSessionQuestionId()),
                        row.getAnswerText(),
                        row.getFollowUpQuestion(),
                        row.getFollowUpAnswer(),
                        followUpStatus(row),
                        TimeUtil.toOffset(row.getAnsweredAt()),
                        TimeUtil.toOffset(row.getFollowUpAnsweredAt())))
                .toList();
        return new InterviewSessionView(
                String.valueOf(session.getId()),
                String.valueOf(session.getDirectionId()),
                session.getDifficulty(),
                session.getPosition(),
                session.getRound(),
                session.getStatus(),
                session.getCurrentIndex(),
                TimeUtil.toOffset(session.getStartedAt()),
                TimeUtil.toOffset(session.getExpiresAt()),
                TimeUtil.toOffset(session.getSubmittedAt()),
                TimeUtil.toOffset(session.getLastActivityAt()),
                questions,
                answers,
                (int) rows.stream()
                        .filter(row -> row.getAnswerText() != null
                                && row.getFollowUpQuestion() != null)
                        .count(),
                rows.size(),
                canSubmit(rows));
    }

    public InterviewQuestionPublic toPublic(InterviewQuestionRow row) {
        return new InterviewQuestionPublic(
                String.valueOf(row.getSessionQuestionId()),
                row.getQuestionText(),
                row.getDifficulty(),
                row.getPosition(),
                row.getRound(),
                row.getQuestionType(),
                row.getParentId() == null ? null : String.valueOf(row.getParentId()));
    }

    public String followUpStatus(InterviewQuestionRow row) {
        if (row.getAnswerText() == null) {
            return null;
        }
        if (row.getFollowUpQuestion() == null) {
            return "pending";
        }
        if (row.getFollowUpQuestion().isEmpty()) {
            return "none";
        }
        return "answered";
    }

    public boolean canSubmit(List<InterviewQuestionRow> rows) {
        if (rows.size() < 5) {
            return false;
        }
        for (InterviewQuestionRow row : rows) {
            // 每题必须已作答，且追问决策已完成（NULL 表示生成中 / 失败）
            if (row.getAnswerText() == null || row.getFollowUpQuestion() == null) {
                return false;
            }
        }
        return true;
    }
}