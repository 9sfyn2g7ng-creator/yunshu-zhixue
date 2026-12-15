package com.yunshu.zhixue.modules.practice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.ai.OpenAiCompatibleClient;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.modules.practice.dto.WrongQuestionAiDiagnosisResponse;
import com.yunshu.zhixue.modules.practice.dto.WrongQuestionAiExplainResponse;
import com.yunshu.zhixue.modules.practice.dto.WrongQuestionDetailResponse;
import com.yunshu.zhixue.modules.practice.mapper.WrongQuestionMapper;
import com.yunshu.zhixue.modules.practice.mapper.row.WrongQuestionDiagnosisRow;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 错题本 AI 能力：单题讲解与薄弱点诊断。
 *
 * <p>只使用当前学员自己的错题；AI 未配置或调用失败时返回 503，不伪造讲解内容。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WrongBookAiService {

    public static final String EXPLAIN_PROMPT_VERSION = "wrong-explain-v1";
    public static final String DIAGNOSIS_PROMPT_VERSION = "wrong-diagnosis-v1";

    private static final int DIAGNOSIS_SAMPLE_LIMIT = 200;
    private static final int DIAGNOSIS_PROMPT_SAMPLES = 30;

    private static final String EXPLAIN_SYSTEM = """
            你是一名耐心的开发学科辅导老师。请结合题目、正确答案、解析、得分点和学员最近一次作答，用中文讲解。
            如果学员没有提出具体追问，按以下结构输出，不要使用 Markdown 代码块：
            错因分析：
            核心知识点：
            正确思路：
            易错点：
            如果学员提出了追问，直接回答追问，必要时引用题目中的具体细节。
            要求：准确、具体、不超过 800 字；不要编造题目中没有的知识；只输出正文。""";

    private static final String DIAGNOSIS_SYSTEM = """
            你是一名开发学习教练。请根据学员的错题统计和题目样本，输出一个 JSON 对象：
            {"summary":"","weak_points":[],"error_patterns":[],"suggestions":[]}
            要求：
            1. summary 用一句话总结当前最需要补强的方向；
            2. weak_points 3-6 条具体知识点；
            3. error_patterns 2-4 条常见错误模式；
            4. suggestions 3-5 条可执行的复习建议；
            5. 只输出 JSON，不要 Markdown，不要解释，不要编造样本中没有的题目。""";

    private final WrongBookService wrongBookService;
    private final WrongQuestionMapper wrongQuestionMapper;
    private final OpenAiCompatibleClient aiClient;
    private final ObjectMapper objectMapper;

    public WrongQuestionAiExplainResponse explain(Long studentId, Long questionId, String userQuestion) {
        WrongQuestionDetailResponse detail = wrongBookService.detail(studentId, questionId);
        ensureAiReady("AI 错题讲解");
        String latestAnswer = wrongQuestionMapper.selectLatestAnswer(studentId, questionId);
        String prompt = buildExplainPrompt(detail, latestAnswer, userQuestion);
        String content = aiClient.chat(EXPLAIN_SYSTEM, prompt, 1200, 0.3);
        if (!StringUtils.hasText(content)) {
            throw aiUnavailable("AI 讲解失败，请稍后重试");
        }
        return new WrongQuestionAiExplainResponse(content.trim(), aiClient.model(),
                EXPLAIN_PROMPT_VERSION);
    }

    public WrongQuestionAiDiagnosisResponse diagnose(Long studentId, Long courseId, Long stageId) {
        List<WrongQuestionDiagnosisRow> rows = wrongQuestionMapper.selectForDiagnosis(
                studentId, courseId, stageId, DIAGNOSIS_SAMPLE_LIMIT);
        List<WrongQuestionAiDiagnosisResponse.CourseStat> courses = aggregateCourses(rows);
        if (rows.isEmpty()) {
            return new WrongQuestionAiDiagnosisResponse(
                    0, courses, "当前范围暂无错题，先去做几道题再来诊断吧。",
                    List.of(), List.of(), List.of(), "none", null);
        }
        ensureAiReady("AI 薄弱点诊断");
        String raw = aiClient.chat(DIAGNOSIS_SYSTEM, buildDiagnosisPrompt(rows, courses),
                1800, 0.2);
        if (!StringUtils.hasText(raw)) {
            throw aiUnavailable("AI 诊断失败，请稍后重试");
        }
        try {
            JsonNode root = objectMapper.readTree(extractJson(raw));
            String summary = root.path("summary").asText("").trim();
            List<String> weakPoints = readStringList(root.path("weak_points"));
            List<String> errorPatterns = readStringList(root.path("error_patterns"));
            List<String> suggestions = readStringList(root.path("suggestions"));
            if (summary.isEmpty() && weakPoints.isEmpty() && errorPatterns.isEmpty()
                    && suggestions.isEmpty()) {
                throw new IllegalStateException("诊断结果为空");
            }
            return new WrongQuestionAiDiagnosisResponse(
                    rows.size(), courses, summary, weakPoints, errorPatterns, suggestions,
                    aiClient.model(), DIAGNOSIS_PROMPT_VERSION);
        } catch (Exception ex) {
            log.warn("AI 错题诊断解析失败 studentId={} reason={}", studentId, ex.getMessage());
            throw aiUnavailable("AI 诊断结果解析失败，请重试");
        }
    }

    private String buildExplainPrompt(WrongQuestionDetailResponse detail, String latestAnswer,
                                      String userQuestion) {
        WrongQuestionDetailResponse.WrongQuestionDetail question = detail.question();
        StringBuilder prompt = new StringBuilder();
        prompt.append("题目类型：").append(questionType(question.type())).append('\n');
        prompt.append("题干：").append(cut(question.stem(), 1500)).append('\n');
        if (question.options() != null && !question.options().isNull()) {
            prompt.append("选项：").append(cut(jsonText(question.options()), 1200)).append('\n');
        }
        prompt.append("正确答案：").append(cut(jsonText(question.answer()), 800)).append('\n');
        prompt.append("解析：").append(cut(question.explanation(), 1500)).append('\n');
        prompt.append("得分点：").append(cut(jsonText(question.scorePoints()), 800)).append('\n');
        prompt.append("学员最近一次作答：").append(cut(jsonText(readJson(latestAnswer)), 1200))
                .append('\n');
        prompt.append("学员追问：").append(StringUtils.hasText(userQuestion)
                ? cut(userQuestion, 500) : "无").append('\n');
        prompt.append("\n请按系统要求输出正文。");
        return prompt.toString();
    }

    private String buildDiagnosisPrompt(List<WrongQuestionDiagnosisRow> rows,
                                        List<WrongQuestionAiDiagnosisResponse.CourseStat> courses) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("错题总数：").append(rows.size()).append('\n');
        prompt.append("按课程：\n");
        for (WrongQuestionAiDiagnosisResponse.CourseStat course : courses) {
            prompt.append("- ").append(course.courseName());
            if (StringUtils.hasText(course.stageName())) {
                prompt.append("（").append(course.stageName()).append("）");
            }
            prompt.append("：").append(course.count()).append(" 题\n");
        }
        Map<String, Long> byType = new LinkedHashMap<>();
        Map<String, Long> byDifficulty = new LinkedHashMap<>();
        for (WrongQuestionDiagnosisRow row : rows) {
            byType.merge(questionType(row.getType()), 1L, Long::sum);
            byDifficulty.merge("basic".equals(row.getDifficulty()) ? "基础" : "进阶", 1L,
                    Long::sum);
        }
        prompt.append("按题型：").append(formatCounts(byType)).append('\n');
        prompt.append("按难度：").append(formatCounts(byDifficulty)).append("\n\n");
        prompt.append("题目样本（最多 ").append(DIAGNOSIS_PROMPT_SAMPLES).append(" 条）：\n");
        int limit = Math.min(rows.size(), DIAGNOSIS_PROMPT_SAMPLES);
        for (int i = 0; i < limit; i++) {
            WrongQuestionDiagnosisRow row = rows.get(i);
            prompt.append(i + 1).append(". [").append(row.getCourseName()).append("] [")
                    .append(questionType(row.getType())).append("] ")
                    .append(cut(row.getStem(), 220)).append('\n');
        }
        prompt.append("\n请按系统要求只输出 JSON。");
        return prompt.toString();
    }

    private List<WrongQuestionAiDiagnosisResponse.CourseStat> aggregateCourses(
            List<WrongQuestionDiagnosisRow> rows) {
        Map<Long, CourseAccumulator> map = new LinkedHashMap<>();
        for (WrongQuestionDiagnosisRow row : rows) {
            CourseAccumulator item = map.computeIfAbsent(row.getCourseId(),
                    id -> new CourseAccumulator(row.getCourseId(), row.getCourseName(),
                            row.getStageName()));
            item.count++;
        }
        return map.values().stream()
                .sorted(Comparator.comparingLong(CourseAccumulator::count).reversed()
                        .thenComparing(CourseAccumulator::courseName))
                .map(item -> new WrongQuestionAiDiagnosisResponse.CourseStat(
                        String.valueOf(item.courseId), item.courseName, item.stageName, item.count))
                .toList();
    }

    private String formatCounts(Map<String, Long> counts) {
        List<String> parts = new ArrayList<>();
        counts.forEach((key, value) -> parts.add(key + " " + value));
        return String.join(" · ", parts);
    }

    private List<String> readStringList(JsonNode node) {
        if (!node.isArray()) {
            return List.of();
        }
        List<String> items = new ArrayList<>();
        node.forEach(item -> {
            String value = item.asText("").trim();
            if (!value.isEmpty()) {
                items.add(value);
            }
        });
        return items;
    }

    private JsonNode readJson(String json) {
        if (!StringUtils.hasText(json)) {
            return objectMapper.getNodeFactory().nullNode();
        }
        try {
            JsonNode node = objectMapper.readTree(json);
            return node == null ? objectMapper.getNodeFactory().nullNode() : node;
        } catch (Exception ex) {
            return objectMapper.getNodeFactory().nullNode();
        }
    }

    private String jsonText(JsonNode node) {
        if (node == null || node.isNull()) {
            return "无";
        }
        if (node.isTextual()) {
            return node.asText();
        }
        if (node.isArray()) {
            List<String> values = new ArrayList<>();
            node.forEach(item -> values.add(item.isTextual() ? item.asText() : item.toString()));
            return String.join("；", values);
        }
        return node.toString();
    }

    private String questionType(String type) {
        if ("judgment".equals(type)) return "判断题";
        if ("single".equals(type)) return "单选题";
        if ("multiple".equals(type)) return "多选题";
        if ("short".equals(type)) return "简答题";
        return type == null ? "未知" : type;
    }

    private String cut(String text, int max) {
        if (!StringUtils.hasText(text)) {
            return "无";
        }
        String value = text.trim();
        return value.length() <= max ? value : value.substring(0, max) + "…";
    }

    private String extractJson(String raw) {
        String value = raw.trim();
        if (value.startsWith("```")) {
            int firstLine = value.indexOf('\n');
            value = firstLine >= 0 ? value.substring(firstLine + 1) : value;
            int end = value.lastIndexOf("```");
            if (end >= 0) {
                value = value.substring(0, end);
            }
        }
        int start = value.indexOf('{');
        int end = value.lastIndexOf('}');
        if (start >= 0 && end > start) {
            value = value.substring(start, end + 1);
        }
        return value.trim();
    }

    private void ensureAiReady(String action) {
        if (!aiClient.isEnabled()) {
            throw aiUnavailable(action + "暂不可用，请先在服务端配置 AI 模型");
        }
    }

    private BusinessException aiUnavailable(String message) {
        return new BusinessException(ErrorCode.SERVICE_UNAVAILABLE, HttpStatus.SERVICE_UNAVAILABLE,
                message, List.of());
    }

    private static final class CourseAccumulator {
        private final Long courseId;
        private final String courseName;
        private final String stageName;
        private long count;

        private CourseAccumulator(Long courseId, String courseName, String stageName) {
            this.courseId = courseId;
            this.courseName = courseName;
            this.stageName = stageName;
        }

        private Long courseId() {
            return courseId;
        }

        private String courseName() {
            return courseName;
        }

        private String stageName() {
            return stageName;
        }

        private long count() {
            return count;
        }
    }
}