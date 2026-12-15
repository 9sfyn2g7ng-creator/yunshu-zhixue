package com.yunshu.zhixue.modules.practice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.practice.dto.CreatePracticeSessionRequest;
import com.yunshu.zhixue.modules.practice.dto.PracticeSessionCreateResponse;
import com.yunshu.zhixue.modules.practice.entity.PracticeSession;
import com.yunshu.zhixue.modules.practice.entity.PracticeSessionQuestion;
import com.yunshu.zhixue.modules.practice.mapper.PracticeAnswerMapper;
import com.yunshu.zhixue.modules.practice.mapper.PracticeCandidateMapper;
import com.yunshu.zhixue.modules.practice.mapper.PracticeScopeMapper;
import com.yunshu.zhixue.modules.practice.mapper.PracticeSessionMapper;
import com.yunshu.zhixue.modules.practice.mapper.PracticeSessionQuestionMapper;
import com.yunshu.zhixue.modules.practice.mapper.row.PracticeScopeRow;
import com.yunshu.zhixue.modules.practice.mapper.row.QuestionCandidateRow;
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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 练习组题与会话创建。
 */
@Service
@RequiredArgsConstructor
public class PracticeAssemblyService {

    private static final Set<String> MODES = Set.of("stage", "course", "wrong", "exam");
    private static final Set<String> ORDERS = Set.of("sequence", "random");
    private static final List<String> TYPE_ORDER = List.of("judgment", "single", "multiple", "short");
    private static final Map<String, String> TYPE_LABELS = Map.of(
            "judgment", "判断题",
            "single", "单选题",
            "multiple", "多选题",
            "short", "简答题");
    private static final int MAX_WRONG_PICK = 100;
    private static final int EXAM_QUESTION_COUNT = 20;
    private static final int EXAM_DURATION_MINUTES = 30;

    private final PracticeSessionMapper sessionMapper;
    private final PracticeSessionQuestionMapper sessionQuestionMapper;
    private final PracticeAnswerMapper answerMapper;
    private final PracticeScopeMapper scopeMapper;
    private final PracticeCandidateMapper candidateMapper;
    private final PracticeSessionViewAssembler viewAssembler;

    public record AssembleResult(PracticeSessionCreateResponse response, boolean created) {
    }

    @Transactional
    public AssembleResult create(Long studentId, CreatePracticeSessionRequest request) {
        String mode = normalizeMode(request.mode());
        String order = normalizeOrder(mode, request.order());
        LocalDateTime now = LocalDateTime.now(TimeUtil.SHANGHAI);

        return switch (mode) {
            case "stage" -> createScoped(studentId, "stage", request.scopeId(), normalizeCount(request.count()),
                    order, now);
            case "course" -> createScoped(studentId, "course", request.scopeId(), normalizeCount(request.count()),
                    order, now);
            case "exam" -> createExam(studentId, request.scopeId(), now);
            case "wrong" -> createWrong(studentId, request, order, now);
            default -> throw new IllegalStateException("Unexpected mode: " + mode);
        };
    }

    private AssembleResult createScoped(Long studentId, String mode, Long scopeId, int count,
                                        String order, LocalDateTime now) {
        if (scopeId == null) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_SCOPE_INVALID, "请选择练习范围");
        }
        PracticeScopeRow scope = "stage".equals(mode)
                ? scopeMapper.selectStage(scopeId)
                : scopeMapper.selectCourse(scopeId);
        assertOnline(scope, mode);

        List<QuestionCandidateRow> candidates = "stage".equals(mode)
                ? candidateMapper.selectStageCandidates(scopeId)
                : candidateMapper.selectCourseCandidates(scopeId);

        if ("sequence".equals(order)) {
            // 题量不足时会话保存的是实际题量，续刷按同样的可用题量匹配。
            int actualCount = expectedPracticeCount(candidates, count);
            PracticeSession existing = sessionMapper.selectResumable(studentId, mode,
                    "stage".equals(mode) ? scopeId : null,
                    "course".equals(mode) ? scopeId : null,
                    actualCount, now);
            if (existing != null) {
                return new AssembleResult(new PracticeSessionCreateResponse(
                        viewAssembler.toView(existing), List.of(), compositionOf(existing)), false);
            }
        }

        Selection selection = selectPractice(candidates, count, order);
        PracticeSession session = persist(studentId, mode,
                "stage".equals(mode) ? scopeId : null,
                "course".equals(mode) ? scopeId : null,
                title(mode, scope), order, selection, now);
        return new AssembleResult(new PracticeSessionCreateResponse(
                viewAssembler.toView(session), selection.warnings(), selection.composition()), true);
    }

    private AssembleResult createExam(Long studentId, Long stageId, LocalDateTime now) {
        if (stageId == null) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_SCOPE_INVALID, "请选择模考阶段");
        }
        PracticeScopeRow scope = scopeMapper.selectStage(stageId);
        assertOnline(scope, "exam");

        List<QuestionCandidateRow> candidates = candidateMapper.selectStageCandidates(stageId);
        Set<Long> done = new HashSet<>(candidateMapper.selectDoneQuestionIds(studentId, stageId));
        Selection selection = selectExam(candidates, done);
        PracticeSession session = persist(studentId, "exam", stageId, null,
                title("exam", scope), "random", selection, now);
        session.setDeadlineAt(now.plusMinutes(EXAM_DURATION_MINUTES));
        sessionMapper.updateById(session);
        return new AssembleResult(new PracticeSessionCreateResponse(
                viewAssembler.toView(session), selection.warnings(), selection.composition()), true);
    }

    private AssembleResult createWrong(Long studentId, CreatePracticeSessionRequest request,
                                       String order, LocalDateTime now) {
        Long courseFilter = request.scopeId();
        PracticeScopeRow courseScope = null;
        if (courseFilter != null) {
            courseScope = scopeMapper.selectCourse(courseFilter);
            assertOnline(courseScope, "course");
        }
        if (request.questionIds() != null && request.sourceSessionId() != null) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_SCOPE_INVALID,
                    "question_ids 与 source_session_id 只能二选一");
        }

        List<Long> limitIds = null;
        List<String> warnings = new ArrayList<>();
        if (request.sourceSessionId() != null) {
            PracticeSession source = sessionMapper.selectById(request.sourceSessionId());
            if (source == null || !source.getStudentId().equals(studentId)) {
                throw BusinessException.unprocessable(ErrorCode.PRACTICE_SCOPE_INVALID,
                        "来源练习不存在或不属于本人");
            }
            if (!"submitted".equals(source.getStatus())) {
                throw BusinessException.unprocessable(ErrorCode.PRACTICE_SCOPE_INVALID,
                        "来源练习尚未提交");
            }
            limitIds = candidateMapper.selectWrongQuestionIds(source.getId());
            if (limitIds.isEmpty()) {
                throw BusinessException.unprocessable(ErrorCode.PRACTICE_QUESTION_INSUFFICIENT,
                        "该轮练习没有错题");
            }
        } else if (request.questionIds() != null) {
            Set<Long> unique = new LinkedHashSet<>(request.questionIds());
            if (unique.isEmpty()) {
                throw BusinessException.unprocessable(ErrorCode.PRACTICE_SCOPE_INVALID,
                        "请选择要重练的错题");
            }
            if (unique.size() > MAX_WRONG_PICK) {
                throw BusinessException.unprocessable(ErrorCode.PRACTICE_SCOPE_INVALID,
                        "单次错题重练最多 " + MAX_WRONG_PICK + " 题");
            }
            limitIds = new ArrayList<>(unique);
        }

        List<QuestionCandidateRow> candidates = candidateMapper.selectWrongCandidates(
                studentId, courseFilter, limitIds);
        if (request.questionIds() != null && candidates.size() < limitIds.size()) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_SCOPE_INVALID,
                    "存在不在本人错题本或已下架的题目");
        }
        if (candidates.isEmpty()) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_QUESTION_INSUFFICIENT,
                    "错题本暂无可重练题目");
        }
        if (candidates.size() > MAX_WRONG_PICK) {
            candidates = new ArrayList<>(candidates.subList(0, MAX_WRONG_PICK));
            warnings.add("错题超过 " + MAX_WRONG_PICK + " 道，本轮仅抽取最近答错的 " + MAX_WRONG_PICK + " 道");
        }

        List<QuestionCandidateRow> ordered = new ArrayList<>(candidates);
        if ("random".equals(order)) {
            Collections.shuffle(ordered, ThreadLocalRandom.current());
        } else {
            ordered.sort(Comparator.comparing(QuestionCandidateRow::getId));
        }
        Map<String, Integer> composition = compositionOf(ordered);
        Selection selection = new Selection(ordered, composition, warnings);

        PracticeSession session = persist(studentId, "wrong", null, null,
                title("wrong", courseScope), order, selection, now);
        return new AssembleResult(new PracticeSessionCreateResponse(
                viewAssembler.toView(session), warnings, composition), true);
    }

    private int expectedPracticeCount(List<QuestionCandidateRow> candidates, int count) {
        Map<String, List<QuestionCandidateRow>> byType = groupByType(candidates);
        Map<String, Integer> quotas = practiceQuotas(count);
        int expected = 0;
        for (String type : TYPE_ORDER) {
            expected += Math.min(quotas.get(type), byType.getOrDefault(type, List.of()).size());
        }
        return expected;
    }

    private Map<String, Integer> practiceQuotas(int count) {
        int single = (int) Math.round(count * 0.4);
        int judgment = (int) Math.round(count * 0.2);
        int multiple = (int) Math.round(count * 0.2);
        int shortCount = count - single - judgment - multiple;
        Map<String, Integer> quotas = new LinkedHashMap<>();
        quotas.put("judgment", judgment);
        quotas.put("single", single);
        quotas.put("multiple", multiple);
        quotas.put("short", shortCount);
        return quotas;
    }

    private Selection selectPractice(List<QuestionCandidateRow> candidates, int count, String order) {
        Map<String, List<QuestionCandidateRow>> byType = groupByType(candidates);
        Map<String, Integer> quotas = practiceQuotas(count);

        List<QuestionCandidateRow> chosen = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        for (String type : TYPE_ORDER) {
            List<QuestionCandidateRow> pool = new ArrayList<>(byType.getOrDefault(type, List.of()));
            if ("random".equals(order)) {
                Collections.shuffle(pool, ThreadLocalRandom.current());
            } else {
                pool.sort(Comparator.comparing(QuestionCandidateRow::getId));
            }
            int target = quotas.get(type);
            int actual = Math.min(target, pool.size());
            if (actual < target) {
                warnings.add(TYPE_LABELS.get(type) + "不足，已抽取 " + actual + " 道（目标 " + target + " 道）");
            }
            chosen.addAll(pool.subList(0, actual));
        }
        if (chosen.isEmpty()) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_QUESTION_INSUFFICIENT,
                    "该范围暂无可练习题目");
        }
        if (chosen.size() < count) {
            warnings.add("题量不足，本轮实际 " + chosen.size() + " 道（请求 " + count + " 道）");
        }
        if ("sequence".equals(order)) {
            chosen.sort(Comparator.comparing(QuestionCandidateRow::getId));
        } else {
            Collections.shuffle(chosen, ThreadLocalRandom.current());
        }
        return new Selection(chosen, compositionOf(chosen), warnings);
    }

    private Selection selectExam(List<QuestionCandidateRow> candidates, Set<Long> done) {
        Map<String, List<QuestionCandidateRow>> byType = groupByType(candidates);
        Map<String, Integer> quotas = new LinkedHashMap<>();
        quotas.put("judgment", 5);
        quotas.put("single", 10);
        quotas.put("multiple", 3);
        quotas.put("short", 2);

        List<QuestionCandidateRow> chosen = new ArrayList<>();
        Set<Long> used = new HashSet<>();
        List<String> shortages = new ArrayList<>();
        for (String type : TYPE_ORDER) {
            int quota = quotas.get(type);
            int basicTarget = (int) Math.round(quota * 0.7);
            List<QuestionCandidateRow> ordered = preferNotDone(byType.getOrDefault(type, List.of()), done);
            int basicGot = take(ordered, "basic", basicTarget, used, chosen);
            int advancedGot = take(ordered, "advanced", quota - basicTarget, used, chosen);
            int filled = basicGot + advancedGot;
            if (filled < quota) {
                filled += takeAny(ordered, quota - filled, used, chosen);
            }
            if (filled < quota) {
                shortages.add(TYPE_LABELS.get(type) + "仅 " + filled + " 道（需要 " + quota + " 道）");
            }
        }
        if (!shortages.isEmpty()) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_QUESTION_INSUFFICIENT,
                    "该阶段题目不足，无法组成模拟考试：" + String.join("；", shortages));
        }
        Collections.shuffle(chosen, ThreadLocalRandom.current());
        return new Selection(chosen, compositionOf(chosen), List.of());
    }

    private List<QuestionCandidateRow> preferNotDone(List<QuestionCandidateRow> pool, Set<Long> done) {
        List<QuestionCandidateRow> notDone = new ArrayList<>();
        List<QuestionCandidateRow> finished = new ArrayList<>();
        for (QuestionCandidateRow row : pool) {
            if (done.contains(row.getId())) {
                finished.add(row);
            } else {
                notDone.add(row);
            }
        }
        Collections.shuffle(notDone, ThreadLocalRandom.current());
        Collections.shuffle(finished, ThreadLocalRandom.current());
        notDone.addAll(finished);
        return notDone;
    }

    private int take(List<QuestionCandidateRow> ordered, String difficulty, int wanted,
                     Set<Long> used, List<QuestionCandidateRow> chosen) {
        int taken = 0;
        if (wanted <= 0) {
            return 0;
        }
        for (QuestionCandidateRow row : ordered) {
            if (taken >= wanted) {
                break;
            }
            if (!used.contains(row.getId()) && difficulty.equals(row.getDifficulty())) {
                used.add(row.getId());
                chosen.add(row);
                taken++;
            }
        }
        return taken;
    }

    private int takeAny(List<QuestionCandidateRow> ordered, int wanted,
                        Set<Long> used, List<QuestionCandidateRow> chosen) {
        int taken = 0;
        for (QuestionCandidateRow row : ordered) {
            if (taken >= wanted) {
                break;
            }
            if (!used.contains(row.getId())) {
                used.add(row.getId());
                chosen.add(row);
                taken++;
            }
        }
        return taken;
    }

    private PracticeSession persist(Long studentId, String mode, Long stageId, Long courseId,
                                    String title, String order, Selection selection, LocalDateTime now) {
        PracticeSession session = new PracticeSession();
        session.setStudentId(studentId);
        session.setMode(mode);
        session.setStageId(stageId);
        session.setCourseId(courseId);
        session.setTitle(title);
        session.setOrderType(order);
        session.setQuestionCount(selection.questions().size());
        session.setCurrentIndex(0);
        session.setElapsedMs(0L);
        session.setTimerState("paused");
        session.setStatus("in_progress");
        session.setGradingStatus("none");
        session.setExpiresAt("exam".equals(mode) ? null : now.plusDays(7));
        session.setLastActivityAt(now);
        sessionMapper.insert(session);

        int sort = 0;
        for (QuestionCandidateRow row : selection.questions()) {
            PracticeSessionQuestion link = new PracticeSessionQuestion();
            link.setSessionId(session.getId());
            link.setQuestionId(row.getId());
            link.setSortOrder(sort++);
            sessionQuestionMapper.insert(link);
            answerMapper.upsertAnswer(session.getId(), row.getId(), null);
        }
        return session;
    }

    private void assertOnline(PracticeScopeRow scope, String mode) {
        if (scope == null
                || !"online".equals(scope.getStageStatus())
                || !"online".equals(scope.getDirectionStatus())
                || ("course".equals(mode) && !"online".equals(scope.getCourseStatus()))) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_SCOPE_INVALID,
                    "练习范围不存在或已下架");
        }
    }

    private String title(String mode, PracticeScopeRow scope) {
        return switch (mode) {
            case "stage" -> "阶段自由练习 · " + scope.getStageName();
            case "course" -> "课程专项练习 · " + scope.getCourseName();
            case "exam" -> "模拟考试 · " + scope.getStageName();
            case "wrong" -> scope == null ? "错题重练" : "错题重练 · " + scope.getCourseName();
            default -> "练习";
        };
    }

    private Map<String, Integer> compositionOf(PracticeSession session) {
        Map<String, Integer> composition = emptyComposition();
        sessionQuestionMapper.selectSessionQuestions(session.getId())
                .forEach(row -> composition.merge(row.getType(), 1, Integer::sum));
        return composition;
    }

    private Map<String, Integer> compositionOf(List<QuestionCandidateRow> rows) {
        Map<String, Integer> composition = emptyComposition();
        for (QuestionCandidateRow row : rows) {
            composition.merge(row.getType(), 1, Integer::sum);
        }
        return composition;
    }

    private Map<String, Integer> emptyComposition() {
        Map<String, Integer> composition = new LinkedHashMap<>();
        TYPE_ORDER.forEach(type -> composition.put(type, 0));
        return composition;
    }

    private Map<String, List<QuestionCandidateRow>> groupByType(List<QuestionCandidateRow> rows) {
        Map<String, List<QuestionCandidateRow>> grouped = new HashMap<>();
        for (QuestionCandidateRow row : rows) {
            grouped.computeIfAbsent(row.getType(), key -> new ArrayList<>()).add(row);
        }
        return grouped;
    }

    private String normalizeMode(String mode) {
        if (!StringUtils.hasText(mode) || !MODES.contains(mode)) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_SCOPE_INVALID, "不支持的练习模式");
        }
        return mode;
    }

    private String normalizeOrder(String mode, String order) {
        if ("exam".equals(mode)) {
            return "random";
        }
        if (!StringUtils.hasText(order)) {
            return "random";
        }
        if (!ORDERS.contains(order)) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_SCOPE_INVALID, "不支持的刷题顺序");
        }
        return order;
    }

    private int normalizeCount(Integer count) {
        if (count == null || (count != 10 && count != 20 && count != 30)) {
            throw BusinessException.unprocessable(ErrorCode.PRACTICE_SCOPE_INVALID, "题量只能是 10 / 20 / 30");
        }
        return count;
    }

    private record Selection(
            List<QuestionCandidateRow> questions,
            Map<String, Integer> composition,
            List<String> warnings
    ) {
    }
}