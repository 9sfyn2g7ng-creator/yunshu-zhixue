package com.yunshu.zhixue.modules.interview.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.ai.OpenAiCompatibleClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 面试追问与评分。
 *
 * <p>配置了 OpenAI 兼容模型时优先调用模型；未配置、超时或返回不可解析时自动回退到确定性规则，
 * 保证面试不会因模型异常而作废。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewAiService {

    public static final String RULE_MODEL = "rule-based-v1";
    public static final String RULE_PROMPT = "interview-rule-v1";
    public static final String LLM_PROMPT = "interview-llm-v1";

    private static final String FOLLOW_UP_SYSTEM = """
            你是一名资深开发面试官。请根据题目、参考要点和候选人的回答，判断是否需要追问，并在需要时生成一个需要候选人继续作答的中文追问。
            要求：
            1. 只有当题目属于开放性问题（如项目经历、方案设计、技术选型、排错、性能优化、行为面试等），且候选人的回答有可深挖的具体细节时，才生成追问。
            2. 追问优先围绕候选人的项目经历、实现方案、技术选型、边界条件、排错过程、性能或替代方案深挖。
            3. 结合回答中的具体细节，追问要具体、可回答，不要重复主问题。
            4. 不超过 60 个汉字；只使用中文（技术专有名词除外），只输出追问本身，不要解释、不要编号。
            5. 对于定义、概念、事实、代码输出等封闭题，或回答已经非常完整且没有可深挖的开发细节，只输出：无。""";

    private static final String REPORT_SYSTEM = """
            你是一名资深技术面试官。请根据候选人的面试问答评分：
            - 基础知识（权重 40）
            - 项目经验（权重 35）
            - 表达逻辑（权重 25）
            每个维度给 0-100 的整数分；逐题给出 0-100 分与一段中文点评。点评与总结只使用中文（技术专有名词除外）。
            追问是正式问答的一部分，请结合主问题回答和追问回答一起评分；不要忽略追问回答。
            只输出一个 JSON 对象，不要 Markdown 代码块，不要任何解释。结构必须是：
            {"basic_score":0,"project_score":0,"expression_score":0,
             "reviews":[{"score":0,"comment":""}],
             "strengths":"","weaknesses":"","suggestions":""}
            reviews 必须与题目顺序一致，数量与题目数相同。""";

    private static final List<String> PROJECT_MARKERS = List.of(
            "项目", "负责", "实现", "设计", "优化", "难点", "挑战", "结果", "数据",
            "上线", "用户", "性能", "团队", "排查", "方案", "落地");
    private static final List<String> STRUCTURE_MARKERS = List.of(
            "首先", "其次", "然后", "最后", "第一", "第二", "因为", "所以",
            "例如", "比如", "总结", "综上", "一方面", "另一方面", "具体");
    private static final Pattern SENTENCE = Pattern.compile("[。！？!?；;]");
    private static final Pattern NUMBER = Pattern.compile("\\d+");
    private static final Pattern TEXT = Pattern.compile("[\\u4e00-\\u9fa5a-zA-Z0-9]");

    private final ObjectMapper objectMapper;
    private final OpenAiCompatibleClient aiClient;

    public record AnswerScore(
            BigDecimal score,
            BigDecimal basicScore,
            BigDecimal projectScore,
            BigDecimal expressionScore,
            String comment
    ) {
    }

    public record ReportAnswerInput(
            String questionText,
            String referenceAnswer,
            String answerText,
            String followUpQuestion,
            String followUpAnswer
    ) {
    }

    public record AnswerEvaluation(BigDecimal score, String comment) {
    }

    public record ReportEvaluation(
            BigDecimal basicScore,
            BigDecimal projectScore,
            BigDecimal expressionScore,
            BigDecimal totalScore,
            String strengths,
            String weaknesses,
            String suggestions,
            List<AnswerEvaluation> reviews,
            String modelName,
            String promptVersion
    ) {
    }

    /**
     * 追问：优先调用模型，失败时退回题库预设追问方向。
     */
    public String generateFollowUp(String questionText, String referenceAnswer,
                                   String followUpHint, String answerText) {
        // 只有开放性问题值得追问；封闭题直接跳过，不调用模型。
        if (!isOpenEndedQuestion(questionText)) {
            return "";
        }
        if (aiClient.isEnabled()) {
            String prompt = """
                    题目：%s
                    参考要点：%s
                    候选人回答：%s
                    参考追问方向（可灵活调整）：%s
                    """.formatted(cut(questionText, 500), cut(referenceAnswer, 1200),
                    cut(answerText, 2500), cut(followUpHint, 300));
            String generated = aiClient.chat(FOLLOW_UP_SYSTEM, prompt, 800, 0.4);
            String normalized = normalizeFollowUp(generated);
            if (normalized != null) {
                return normalized;
            }
        }
        return ruleFollowUp(questionText, followUpHint, answerText);
    }

    /**
     * 报告：优先调用模型一次性完成 5 题评分与总结，失败时退回规则评分。
     */
    public ReportEvaluation evaluateReport(String directionName, String difficulty,
                                           List<ReportAnswerInput> inputs) {
        if (aiClient.isEnabled()) {
            ReportEvaluation generated = modelReport(directionName, difficulty, inputs);
            if (generated != null) {
                return generated;
            }
        }
        return ruleReport(inputs);
    }

    /**
     * 规则单题评分，供兜底与单题调试使用。
     */
    public AnswerScore evaluate(String referenceAnswer, String answerText,
                                String followUpQuestion, String followUpAnswer) {
        String answer = answerText == null ? "" : answerText.trim();
        String followUp = followUpAnswer == null ? "" : followUpAnswer.trim();
        String combined = followUp.isEmpty() ? answer : answer + "\n" + followUp;
        double basic = basicScore(referenceAnswer, answer);
        double project = projectScore(combined, followUpQuestion, followUpAnswer);
        double expression = expressionScore(combined, followUpQuestion, followUpAnswer);
        double weighted = basic * 0.4 + project * 0.35 + expression * 0.25;

        BigDecimal basicValue = decimal(basic);
        BigDecimal projectValue = decimal(project);
        BigDecimal expressionValue = decimal(expression);
        BigDecimal score = decimal(weighted);
        return new AnswerScore(score, basicValue, projectValue, expressionValue,
                comment(basic, project, expression, followUpQuestion, followUpAnswer));
    }

    private ReportEvaluation modelReport(String directionName, String difficulty,
                                         List<ReportAnswerInput> inputs) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("方向：").append(directionName == null ? "未指定" : directionName)
                .append("；难度：").append("basic".equals(difficulty) ? "基础" : "进阶").append('\n');
        for (int i = 0; i < inputs.size(); i++) {
            ReportAnswerInput input = inputs.get(i);
            prompt.append('\n').append(i + 1).append(". 题目：").append(cut(input.questionText(), 600)).append('\n');
            prompt.append("参考要点：").append(cut(input.referenceAnswer(), 1200)).append('\n');
            prompt.append("候选人回答：").append(cut(input.answerText(), 1800)).append('\n');
            prompt.append("追问：").append(StringUtils.hasText(input.followUpQuestion())
                    ? cut(input.followUpQuestion(), 400) : "无").append('\n');
            prompt.append("追问回答：").append(StringUtils.hasText(input.followUpAnswer())
                    ? cut(input.followUpAnswer(), 1200) : "无").append('\n');
        }
        prompt.append("\n请按系统要求只输出 JSON。");

        String raw = aiClient.chat(REPORT_SYSTEM, prompt.toString(), 3000, 0.2);
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(extractJson(raw));
            double basic = readScore(root.path("basic_score"));
            double project = readScore(root.path("project_score"));
            double expression = readScore(root.path("expression_score"));
            JsonNode reviewsNode = root.path("reviews");
            if (basic < 0 || project < 0 || expression < 0 || !reviewsNode.isArray()
                    || reviewsNode.size() != inputs.size()) {
                throw new IllegalStateException("模型报告字段不完整");
            }
            List<AnswerEvaluation> reviews = new ArrayList<>();
            for (JsonNode review : reviewsNode) {
                double score = readScore(review.path("score"));
                if (score < 0) {
                    throw new IllegalStateException("模型评分缺失");
                }
                reviews.add(new AnswerEvaluation(decimal(score),
                        review.path("comment").asText("").trim()));
            }
            double total = basic * 0.4 + project * 0.35 + expression * 0.25;
            return new ReportEvaluation(
                    decimal(basic), decimal(project), decimal(expression), decimal(total),
                    root.path("strengths").asText("").trim(),
                    root.path("weaknesses").asText("").trim(),
                    root.path("suggestions").asText("").trim(),
                    reviews,
                    aiClient.model(),
                    LLM_PROMPT);
        } catch (Exception ex) {
            log.warn("AI 报告解析失败，回退规则评分 reason={}", ex.getMessage());
            return null;
        }
    }

    private ReportEvaluation ruleReport(List<ReportAnswerInput> inputs) {
        List<AnswerEvaluation> reviews = new ArrayList<>();
        double basicSum = 0;
        double projectSum = 0;
        double expressionSum = 0;
        for (ReportAnswerInput input : inputs) {
            AnswerScore score = evaluate(input.referenceAnswer(), input.answerText(),
                    input.followUpQuestion(), input.followUpAnswer());
            basicSum += score.basicScore().doubleValue();
            projectSum += score.projectScore().doubleValue();
            expressionSum += score.expressionScore().doubleValue();
            reviews.add(new AnswerEvaluation(score.score(), score.comment()));
        }
        int count = Math.max(1, inputs.size());
        double basic = basicSum / count;
        double project = projectSum / count;
        double expression = expressionSum / count;
        double total = basic * 0.4 + project * 0.35 + expression * 0.25;
        return new ReportEvaluation(
                decimal(basic), decimal(project), decimal(expression), decimal(total),
                strengths(basic, project, expression),
                weaknesses(basic, project, expression),
                suggestions(basic, project, expression),
                reviews, RULE_MODEL, RULE_PROMPT);
    }

    private String normalizeFollowUp(String generated) {
        if (!StringUtils.hasText(generated)) {
            return null;
        }
        String value = generated.trim().split("\\R")[0].trim();
        value = value.replaceFirst("^追问[：:]\\s*", "");
        if ((value.startsWith("\"") && value.endsWith("\""))
                || (value.startsWith("“") && value.endsWith("”"))) {
            value = value.substring(1, value.length() - 1).trim();
        }
        String lower = value.toLowerCase(Locale.ROOT);
        if (List.of("无", "没有", "无需追问", "none", "no").contains(lower)) {
            return "";
        }
        if (value.length() > 120) {
            value = value.substring(0, 120);
        }
        if (!value.endsWith("？") && !value.endsWith("?")) {
            value += "？";
        }
        return value;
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

    private String ruleFollowUp(String questionText, String followUpHint, String answerText) {
        if (!StringUtils.hasText(followUpHint) || !isOpenEndedQuestion(questionText)) {
            return "";
        }
        String hint = followUpHint.trim();
        if (answerText != null && answerText.trim().length() < 30) {
            return "你的回答比较简短。请结合具体经历进一步说明：" + hint;
        }
        if (hint.endsWith("？") || hint.endsWith("?")) {
            return hint;
        }
        return "请结合你的回答，进一步说明：" + hint;
    }

    /**
     * AI 未启用时的兜底：只有开放性问题才生成追问，封闭题直接跳过。
     */
    private boolean isOpenEndedQuestion(String questionText) {
        if (!StringUtils.hasText(questionText)) {
            return false;
        }
        return List.of("项目", "经历", "经验", "实践", "设计", "方案", "思路", "场景",
                        "如何", "为什么", "分析", "排查", "优化", "选型", "实现",
                        "难点", "挑战", "谈谈", "举例", "说明", "区别", "介绍", "做过", "看法")
                .stream()
                .anyMatch(questionText::contains);
    }

    private double basicScore(String referenceAnswer, String answer) {
        if (!StringUtils.hasText(referenceAnswer) || answer.isEmpty()) {
            return 0;
        }
        Set<String> reference = bigrams(referenceAnswer);
        if (reference.isEmpty()) {
            return 0;
        }
        Set<String> actual = bigrams(answer);
        long matched = reference.stream().filter(actual::contains).count();
        double coverage = (double) matched / reference.size();
        double length = Math.min(1.0, answer.length() / 200.0);
        return clamp(coverage * 0.65 + length * 0.35);
    }

    private double projectScore(String answer, String followUpQuestion, String followUpAnswer) {
        if (answer.isEmpty()) {
            return 0;
        }
        long markers = PROJECT_MARKERS.stream().filter(answer::contains).count();
        double markerScore = Math.min(1.0, markers / 6.0);
        double length = Math.min(1.0, answer.length() / 260.0);
        Matcher numbers = NUMBER.matcher(answer);
        double specificity = numbers.find() ? 1.0 : 0.35;
        return clamp(markerScore * 0.45 + length * 0.30 + specificity * 0.15 + 0.10);
    }

    private double expressionScore(String answer, String followUpQuestion, String followUpAnswer) {
        if (answer.isEmpty()) {
            return 0;
        }
        long structures = STRUCTURE_MARKERS.stream().filter(answer::contains).count();
        double structureScore = Math.min(1.0, structures / 3.0);
        long sentences = SENTENCE.split(answer).length;
        double sentenceScore = Math.min(1.0, sentences / 4.0);
        double length = Math.min(1.0, answer.length() / 180.0);
        return clamp(structureScore * 0.45 + sentenceScore * 0.25 + length * 0.20 + 0.10);
    }

    private String comment(double basic, double project, double expression,
                           String followUpQuestion, String followUpAnswer) {
        List<String> parts = new ArrayList<>();
        if (basic < 40) {
            parts.add("回答与参考要点的重合度较低，建议先补充核心概念与关键结论。");
        } else if (basic >= 75) {
            parts.add("基础知识覆盖较完整，关键点基本答到。");
        } else {
            parts.add("基础要点有覆盖，但仍可补充更完整的定义与原理。");
        }
        if (project < 50) {
            parts.add("项目细节偏少，可按“背景 - 方案 - 结果”补充实际经历。");
        }
        if (expression < 50) {
            parts.add("表达结构可以更清晰，建议使用“首先 / 其次 / 最后”等层次词。");
        }
        if (parts.size() > 3) {
            return String.join("", parts.subList(0, 3));
        }
        return String.join("", parts);
    }

    private String strengths(double basic, double project, double expression) {
        List<String> parts = new ArrayList<>();
        if (basic >= 70) {
            parts.add("基础知识掌握较扎实，核心概念与关键结论回答到位。");
        }
        if (project >= 70) {
            parts.add("项目经历描述较完整，能结合具体场景展开方案与结果。");
        }
        if (expression >= 70) {
            parts.add("表达有条理，回答结构清晰。");
        }
        return parts.isEmpty() ? "整体完成度较好，能够围绕问题作答。" : String.join("", parts);
    }

    private String weaknesses(double basic, double project, double expression) {
        List<String> parts = new ArrayList<>();
        if (basic < 60) {
            parts.add("基础知识得分偏低，核心概念与原理需要系统复习。");
        }
        if (project < 60) {
            parts.add("项目经验描述偏少，缺少背景、方案与结果的完整展开。");
        }
        if (expression < 60) {
            parts.add("表达结构偏弱，回答层次与逻辑连接不够清晰。");
        }
        return parts.isEmpty() ? "暂无明显短板，建议继续强化项目细节与数据化结果。" : String.join("", parts);
    }

    private String suggestions(double basic, double project, double expression) {
        List<String> parts = new ArrayList<>();
        if (basic < 70) {
            parts.add("按“定义 - 原理 - 场景”复习高频基础题，并用自己的话复述。");
        }
        if (project < 70) {
            parts.add("用“背景 - 目标 - 方案 - 结果”组织项目回答，补充量化指标。");
        }
        if (expression < 70) {
            parts.add("回答前先给结论，再用“首先 / 其次 / 最后”展开。");
        }
        parts.add("追问环节尽量结合刚才的回答补充细节，避免只重复主回答。");
        return String.join("", parts);
    }

    private Set<String> bigrams(String text) {
        String normalized = text.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < normalized.length(); i++) {
            String ch = String.valueOf(normalized.charAt(i));
            if (TEXT.matcher(ch).matches()) {
                sb.append(ch);
            }
        }
        String clean = sb.toString();
        Set<String> grams = new LinkedHashSet<>();
        for (int i = 0; i + 1 < clean.length(); i++) {
            grams.add(clean.substring(i, i + 2));
        }
        return grams;
    }

    private String cut(String text, int max) {
        if (!StringUtils.hasText(text)) {
            return "无";
        }
        String value = text.trim();
        return value.length() <= max ? value : value.substring(0, max) + "…";
    }

    private double clamp(double value) {
        return Math.max(0, Math.min(100, value * 100));
    }

    private double readScore(JsonNode node) {
        double value;
        if (node.isNumber()) {
            value = node.asDouble();
        } else if (node.isTextual()) {
            try {
                value = Double.parseDouble(node.asText().trim());
            } catch (NumberFormatException e) {
                return -1;
            }
        } else {
            return -1;
        }
        return Math.max(0, Math.min(100, value));
    }

    private BigDecimal decimal(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}