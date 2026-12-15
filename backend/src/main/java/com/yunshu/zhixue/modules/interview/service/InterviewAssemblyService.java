package com.yunshu.zhixue.modules.interview.service;

import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.interview.dto.CreateInterviewSessionRequest;
import com.yunshu.zhixue.modules.interview.dto.InterviewSessionCreateResponse;
import com.yunshu.zhixue.modules.interview.entity.InterviewSession;
import com.yunshu.zhixue.modules.interview.entity.InterviewSessionQuestion;
import com.yunshu.zhixue.modules.interview.mapper.InterviewQueryMapper;
import com.yunshu.zhixue.modules.interview.mapper.InterviewSessionMapper;
import com.yunshu.zhixue.modules.interview.mapper.InterviewSessionQuestionMapper;
import com.yunshu.zhixue.modules.interview.mapper.row.InterviewCandidateRow;
import com.yunshu.zhixue.modules.interview.mapper.row.InterviewDirectionRow;
import com.yunshu.zhixue.modules.interview.mapper.row.InterviewQuestionRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 面试组题与会话创建。固定 5 题，优先匹配方向 / 岗位 / 难度 / 轮次，不足时同方向补齐。
 */
@Service
@RequiredArgsConstructor
public class InterviewAssemblyService {

    private static final int QUESTION_COUNT = 5;
    private static final int SESSION_HOURS = 24;
    private static final Set<String> DIFFICULTIES = Set.of("basic", "advanced");

    private final InterviewQueryMapper queryMapper;
    private final InterviewSessionMapper sessionMapper;
    private final InterviewSessionQuestionMapper sessionQuestionMapper;
    private final InterviewSessionViewAssembler viewAssembler;

    public record CreateResult(InterviewSessionCreateResponse response) {
    }

    @Transactional
    public CreateResult create(Long studentId, CreateInterviewSessionRequest request) {
        String difficulty = normalizeDifficulty(request.difficulty());
        if (request.directionId() == null) {
            throw BusinessException.unprocessable(ErrorCode.INTERVIEW_QUESTION_INSUFFICIENT, "请选择面试方向");
        }
        InterviewDirectionRow direction = queryMapper.selectDirection(request.directionId());
        if (direction == null || !"online".equals(direction.getStatus())) {
            throw BusinessException.unprocessable(ErrorCode.INTERVIEW_QUESTION_INSUFFICIENT,
                    "方向不存在或已下架");
        }

        List<InterviewCandidateRow> candidates = queryMapper.selectCandidates(request.directionId());
        if (candidates.size() < QUESTION_COUNT) {
            throw BusinessException.unprocessable(ErrorCode.INTERVIEW_QUESTION_INSUFFICIENT,
                    "该方向面试题不足 5 道，请补充题库后再试");
        }

        String position = defaultPosition(candidates, difficulty);
        String round = defaultRound(candidates);
        Selection selection = select(candidates, position, round, difficulty);

        LocalDateTime now = LocalDateTime.now(TimeUtil.SHANGHAI);
        InterviewSession session = new InterviewSession();
        session.setStudentId(studentId);
        session.setDirectionId(request.directionId());
        session.setDifficulty(difficulty);
        session.setPosition(position);
        session.setRound(round);
        session.setStatus("in_progress");
        session.setCurrentIndex(0);
        session.setStartedAt(now);
        session.setExpiresAt(now.plusHours(SESSION_HOURS));
        session.setLastActivityAt(now);
        sessionMapper.insert(session);

        int sort = 0;
        for (InterviewCandidateRow row : selection.questions()) {
            InterviewSessionQuestion link = new InterviewSessionQuestion();
            link.setSessionId(session.getId());
            link.setQuestionId(row.getId());
            link.setQuestionType("main");
            link.setSortOrder(sort++);
            sessionQuestionMapper.insert(link);
        }

        List<InterviewQuestionRow> rows = sessionQuestionMapper.selectSessionQuestions(session.getId());
        return new CreateResult(new InterviewSessionCreateResponse(
                viewAssembler.toView(session, rows),
                rows.isEmpty() ? null : viewAssembler.toPublic(rows.get(0)),
                selection.warnings()));
    }

    private String defaultPosition(List<InterviewCandidateRow> candidates, String difficulty) {
        Map<String, Long> counts = new HashMap<>();
        for (InterviewCandidateRow row : candidates) {
            counts.merge(row.getPosition(), 1L, Long::sum);
        }
        return counts.entrySet().stream()
                .max(Comparator.<Map.Entry<String, Long>>comparingLong(Map.Entry::getValue)
                        .thenComparing(Map.Entry::getKey))
                .map(Map.Entry::getKey)
                .orElse("通用岗位");
    }

    private String defaultRound(List<InterviewCandidateRow> candidates) {
        boolean hasInitial = candidates.stream().anyMatch(row -> "初试".equals(row.getRound()));
        if (hasInitial) {
            return "初试";
        }
        Map<String, Long> counts = new HashMap<>();
        for (InterviewCandidateRow row : candidates) {
            counts.merge(row.getRound(), 1L, Long::sum);
        }
        return counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("初试");
    }

    private Selection select(List<InterviewCandidateRow> candidates, String position,
                             String round, String difficulty) {
        List<InterviewCandidateRow> exact = new ArrayList<>();
        for (InterviewCandidateRow row : candidates) {
            if (position.equals(row.getPosition()) && round.equals(row.getRound())
                    && difficulty.equals(row.getDifficulty())) {
                exact.add(row);
            }
        }
        Collections.shuffle(exact, ThreadLocalRandom.current());

        List<InterviewCandidateRow> selected = new ArrayList<>(exact.subList(0, Math.min(QUESTION_COUNT, exact.size())));
        Set<Long> used = new HashSet<>();
        selected.forEach(row -> used.add(row.getId()));

        List<String> warnings = new ArrayList<>();
        if (selected.size() < QUESTION_COUNT) {
            List<InterviewCandidateRow> fallback = new ArrayList<>();
            for (InterviewCandidateRow row : candidates) {
                if (!used.contains(row.getId())) {
                    fallback.add(row);
                }
            }
            // 优先同岗位同轮次，其次同难度，最后同方向任意题。
            fallback.sort(Comparator
                    .comparingInt((InterviewCandidateRow row) -> samePositionRound(row, position, round) ? 0 : 1)
                    .thenComparingInt(row -> difficulty.equals(row.getDifficulty()) ? 0 : 1));
            for (InterviewCandidateRow row : fallback) {
                if (selected.size() >= QUESTION_COUNT) {
                    break;
                }
                selected.add(row);
                used.add(row.getId());
            }
            warnings.add("该方向" + ("basic".equals(difficulty) ? "基础" : "进阶")
                    + "题不足，已从其他难度 / 轮次补齐 5 题");
        }
        if (selected.size() < QUESTION_COUNT) {
            throw BusinessException.unprocessable(ErrorCode.INTERVIEW_QUESTION_INSUFFICIENT,
                    "该方向面试题不足 5 道，请补充题库后再试");
        }
        Collections.shuffle(selected, ThreadLocalRandom.current());
        return new Selection(selected, warnings);
    }

    private boolean samePositionRound(InterviewCandidateRow row, String position, String round) {
        return position.equals(row.getPosition()) && round.equals(row.getRound());
    }

    private String normalizeDifficulty(String difficulty) {
        if (!StringUtils.hasText(difficulty) || !DIFFICULTIES.contains(difficulty)) {
            throw BusinessException.unprocessable(ErrorCode.INTERVIEW_ANSWER_INVALID,
                    "难度只能是 basic 或 advanced");
        }
        return difficulty;
    }

    private record Selection(List<InterviewCandidateRow> questions, List<String> warnings) {
    }
}