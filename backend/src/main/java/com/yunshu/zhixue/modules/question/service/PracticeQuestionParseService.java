package com.yunshu.zhixue.modules.question.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.IntNode;
import com.yunshu.zhixue.common.ai.OpenAiCompatibleClient;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.modules.question.dto.ParsedQuestionResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 题目一键识别：文本交给对话模型，截图交给视觉模型，统一归一化成题目表单字段。
 * 只负责识别和填充，不直接创建题目，也不替用户选择所属课程。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PracticeQuestionParseService {

    private static final Set<String> TYPES = Set.of("single", "multiple", "judgment", "short");
    private static final Set<String> IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif");
    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    private static final int MAX_STEM_LENGTH = 5000;
    private static final int MAX_OPTION_LENGTH = 500;
    private static final int MAX_EXPLANATION_LENGTH = 5000;
    private static final int MAX_SCORE_POINT_LENGTH = 500;
    private static final Pattern OPTION_PREFIX = Pattern.compile("^\\s*[A-Ha-h][.、:：)）]\\s*");
    private static final Pattern OPTION_PREFIX_SPACE = Pattern.compile("^\\s*[A-Ha-h]\\s+");
    private static final Pattern LETTERS = Pattern.compile("[A-Ha-h]");

    private static final String SYSTEM_PROMPT = """
            你是题库录入助手。把用户提供的题目解析成 JSON，只输出 JSON，不要 markdown 代码围栏，不要额外解释。
            字段规则：
            - type：single（单选）/ multiple（多选）/ judgment（判断）/ short（简答）
            - stem：完整题干，保留换行和代码块，去掉题号与题型前缀
            - options：单选题和多选题为选项内容数组，不带 A. / A、等字母前缀；判断题和简答题为 []
            - answer：单选题用选项字母如 "B"；多选题用字母数组如 ["A","C"]；判断题用 "正确" 或 "错误"；简答题用参考答案文本
            - explanation：题目原文中的解析；没有就返回空字符串，不要编造
            - difficulty：basic（基础）或 advanced（进阶）；无法判断时用 basic
            - score_points：简答题 3-5 条得分点；其他题型为 []
            JSON 结构示例：
            {"type":"single","stem":"题干","options":["选项一","选项二"],"answer":"B","explanation":"解析","difficulty":"basic","score_points":[]}
            """;

    private static final String IMAGE_PROMPT = """
            请识别图片中的题目。图片可能是题库截图，包含题型、题干、选项、答案和解析。
            按系统要求只输出 JSON，题干和选项保持图片中的原文，不要补写图片里没有的解析。
            """;

    private final OpenAiCompatibleClient ai;
    private final ObjectMapper objectMapper;

    public ParsedQuestionResponse parseText(String text) {
        if (!StringUtils.hasText(text)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "请粘贴题目文本");
        }
        if (!ai.isEnabled()) {
            throw BusinessException.unavailable(ErrorCode.SERVICE_UNAVAILABLE,
                    "AI 识别服务未启用，请检查 AI 配置");
        }
        String raw = ai.chat(SYSTEM_PROMPT, "请解析下面的题目：\n" + text, 2000, 0.1);
        return normalize(raw);
    }

    public ParsedQuestionResponse parseImage(MultipartFile file) {
        if (!ai.isVisionEnabled()) {
            throw BusinessException.unavailable(ErrorCode.SERVICE_UNAVAILABLE,
                    "AI 视觉识别服务未启用，请检查 AI_VISION_MODEL 配置");
        }
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest(ErrorCode.FILE_INVALID, "请选择题目截图");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw BusinessException.unprocessable(ErrorCode.FILE_TOO_LARGE,
                    "题目截图不能超过 5MB");
        }
        String contentType = file.getContentType() == null
                ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        int semicolon = contentType.indexOf(';');
        if (semicolon >= 0) {
            contentType = contentType.substring(0, semicolon).trim();
        }
        if (!IMAGE_TYPES.contains(contentType)) {
            throw BusinessException.unprocessable(ErrorCode.FILE_INVALID,
                    "题目截图只支持 JPG / PNG / WebP / GIF");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw BusinessException.badRequest(ErrorCode.FILE_INVALID, "图片读取失败，请重试");
        }
        String dataUrl = "data:" + contentType + ";base64,"
                + Base64.getEncoder().encodeToString(bytes);
        String raw = ai.chatWithImage(SYSTEM_PROMPT, IMAGE_PROMPT, dataUrl, 2000, 0.1);
        return normalize(raw);
    }

    private ParsedQuestionResponse normalize(String raw) {
        if (!StringUtils.hasText(raw)) {
            throw BusinessException.unavailable(ErrorCode.SERVICE_UNAVAILABLE,
                    "AI 识别失败，请稍后重试");
        }
        JsonNode root = readJson(raw);
        List<String> warnings = new ArrayList<>();

        String type = normalizeType(root, warnings);
        String stem = text(root, "stem");
        if (!StringUtils.hasText(stem)) {
            throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR,
                    "未识别到题干，请换一张更清晰的截图或补充文本");
        }
        stem = truncate(stem, MAX_STEM_LENGTH, "题干超过 5000 字，已截断", warnings);

        List<String> options = normalizeOptions(root.path("options"), type, warnings);
        AnswerOutcome outcome = normalizeAnswer(root.path("answer"), type, options, warnings);
        type = outcome.type();

        String explanation = truncate(text(root, "explanation"), MAX_EXPLANATION_LENGTH,
                "解析超过 5000 字，已截断", warnings);
        String difficulty = normalizeDifficulty(text(root, "difficulty"), warnings);
        List<String> scorePoints = normalizeScorePoints(root.path("score_points"), type, warnings);
        warnings.add("题型、难度、得分点为 AI 识别结果，请人工确认");

        return new ParsedQuestionResponse(
                type,
                stem,
                options,
                outcome.answer(),
                StringUtils.hasText(explanation) ? explanation : null,
                difficulty,
                scorePoints,
                warnings);
    }

    private String normalizeType(JsonNode root, List<String> warnings) {
        String value = root.path("type").asText("").trim().toLowerCase(Locale.ROOT);
        if (value.contains("multi") || value.contains("多选")) {
            return "multiple";
        }
        if (value.contains("judg") || value.contains("判断")) {
            return "judgment";
        }
        if (value.contains("short") || value.contains("简答") || value.contains("问答")) {
            return "short";
        }
        if (value.contains("single") || value.contains("单选")) {
            return "single";
        }
        if (TYPES.contains(value)) {
            return value;
        }

        JsonNode options = root.path("options");
        JsonNode answer = root.path("answer");
        String inferred;
        if (options.isArray() && !options.isEmpty()) {
            inferred = answer.isArray() || lettersOf(answer).size() > 1 ? "multiple" : "single";
        } else {
            String answerText = answer.asText("");
            inferred = containsAny(answerText, "正确", "错误", "对", "错", "true", "false")
                    ? "judgment" : "short";
        }
        warnings.add("未识别到题型，已根据内容推断为 " + inferred);
        return inferred;
    }

    private List<String> normalizeOptions(JsonNode node, String type, List<String> warnings) {
        List<String> options = new ArrayList<>();
        if ("judgment".equals(type) || "short".equals(type)) {
            return options;
        }
        List<String> raw = new ArrayList<>();
        if (node.isArray()) {
            for (JsonNode item : node) {
                if (item.isTextual() || item.isNumber()) {
                    raw.add(item.asText());
                }
            }
        } else if (node.isTextual()) {
            raw.addAll(List.of(node.asText().split("\\r?\\n")));
        }
        for (String item : raw) {
            String value = item == null ? "" : item.trim();
            value = OPTION_PREFIX.matcher(value).replaceFirst("");
            value = OPTION_PREFIX_SPACE.matcher(value).replaceFirst("");
            value = value.trim();
            if (value.isEmpty()) {
                continue;
            }
            if (value.length() > MAX_OPTION_LENGTH) {
                value = value.substring(0, MAX_OPTION_LENGTH);
                warnings.add("选项内容超过 500 字，已截断");
            }
            options.add(value);
        }
        if (options.size() > 8) {
            options = new ArrayList<>(options.subList(0, 8));
            warnings.add("选项超过 8 个，只保留前 8 个");
        }
        if (options.size() < 2) {
            throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR,
                    "未识别到 2-8 个有效选项，请检查题目内容");
        }
        return options;
    }

    private AnswerOutcome normalizeAnswer(JsonNode node, String initialType,
                                          List<String> options, List<String> warnings) {
        if ("judgment".equals(initialType)) {
            int value = parseJudgment(node);
            return new AnswerOutcome("judgment", IntNode.valueOf(value));
        }
        if ("short".equals(initialType)) {
            String answer = answerText(node);
            if (!StringUtils.hasText(answer)) {
                warnings.add("未识别到简答题参考答案，请手动补充");
                answer = "";
            }
            if (answer.length() > MAX_EXPLANATION_LENGTH) {
                answer = answer.substring(0, MAX_EXPLANATION_LENGTH);
                warnings.add("参考答案超过 5000 字，已截断");
            }
            return new AnswerOutcome("short", objectMapper.getNodeFactory().textNode(answer));
        }

        TreeSet<Integer> indices = new TreeSet<>(choiceIndices(node, options.size()));
        if (indices.isEmpty()) {
            throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR,
                    "未识别到正确答案，请手动选择");
        }
        String type = initialType;
        if (indices.size() > 1 && "single".equals(type)) {
            type = "multiple";
            warnings.add("答案包含多个选项，已按多选题处理");
        }
        if (indices.size() == 1 && "multiple".equals(type)) {
            type = "single";
            warnings.add("只识别到一个答案，已按单选题处理");
        }
        if (indices.size() > 1) {
            ArrayNode array = objectMapper.createArrayNode();
            indices.forEach(array::add);
            return new AnswerOutcome(type, array);
        }
        return new AnswerOutcome(type, IntNode.valueOf(indices.first()));
    }

    private List<Integer> choiceIndices(JsonNode node, int optionCount) {
        LinkedHashSet<Integer> indices = new LinkedHashSet<>();
        if (node == null || node.isMissingNode() || node.isNull()) {
            return List.of();
        }
        if (node.isArray()) {
            for (JsonNode item : node) {
                collectChoiceIndices(item, optionCount, indices);
            }
        } else {
            collectChoiceIndices(node, optionCount, indices);
        }
        for (int index : indices) {
            if (index < 0 || index >= optionCount) {
                throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR,
                        "答案超出选项范围，请检查题目内容");
            }
        }
        return new ArrayList<>(indices);
    }

    private void collectChoiceIndices(JsonNode node, int optionCount, Set<Integer> indices) {
        if (node == null || node.isNull()) {
            return;
        }
        if (node.isNumber()) {
            int index = node.asInt();
            if (index < 0 || index >= optionCount) {
                throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR,
                        "答案超出选项范围，请检查题目内容");
            }
            indices.add(index);
            return;
        }
        String value = node.asText("").trim();
        if (value.isEmpty()) {
            return;
        }
        Matcher matcher = LETTERS.matcher(value);
        boolean found = false;
        while (matcher.find()) {
            found = true;
            indices.add(Character.toUpperCase(matcher.group().charAt(0)) - 'A');
        }
        if (found) {
            return;
        }
        if (value.matches("\\d+")) {
            int index = Integer.parseInt(value);
            if (index < 0 || index >= optionCount) {
                throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR,
                        "答案超出选项范围，请检查题目内容");
            }
            indices.add(index);
        }
    }

    private int parseJudgment(JsonNode node) {
        if (node == null || node.isNull()) {
            throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR,
                    "未识别到判断题答案，请手动选择");
        }
        if (node.isBoolean()) {
            return node.asBoolean() ? 1 : 0;
        }
        if (node.isNumber()) {
            return node.asInt() == 0 ? 0 : 1;
        }
        String value = node.asText("").trim().toLowerCase(Locale.ROOT);
        if (value.contains("不正确") || value.contains("错误") || value.contains("错")
                || value.contains("false") || value.contains("否") || "0".equals(value)) {
            return 0;
        }
        if (value.contains("正确") || value.contains("对") || value.contains("true")
                || value.contains("是") || "1".equals(value)) {
            return 1;
        }
        throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR,
                "未识别到判断题答案，请手动选择");
    }

    private String answerText(JsonNode node) {
        if (node == null || node.isNull()) {
            return "";
        }
        if (node.isTextual()) {
            return node.asText().trim();
        }
        if (node.isArray()) {
            List<String> parts = new ArrayList<>();
            for (JsonNode item : node) {
                if (item.isTextual() || item.isNumber()) {
                    parts.add(item.asText());
                }
            }
            return String.join("\n", parts).trim();
        }
        if (node.isNumber() || node.isBoolean()) {
            return node.asText();
        }
        return "";
    }

    private List<String> normalizeScorePoints(JsonNode node, String type, List<String> warnings) {
        List<String> points = new ArrayList<>();
        if (!"short".equals(type)) {
            return points;
        }
        List<String> raw = new ArrayList<>();
        if (node.isArray()) {
            for (JsonNode item : node) {
                if (item.isTextual() || item.isNumber()) {
                    raw.add(item.asText());
                }
            }
        } else if (node.isTextual()) {
            raw.addAll(List.of(node.asText().split("\\r?\\n")));
        }
        for (String item : raw) {
            String value = item == null ? "" : item.trim();
            value = OPTION_PREFIX.matcher(value).replaceFirst("");
            value = OPTION_PREFIX_SPACE.matcher(value).replaceFirst("");
            value = value.trim();
            if (value.isEmpty()) {
                continue;
            }
            if (value.length() > MAX_SCORE_POINT_LENGTH) {
                value = value.substring(0, MAX_SCORE_POINT_LENGTH);
                warnings.add("得分点超过 500 字，已截断");
            }
            points.add(value);
        }
        if (points.size() > 5) {
            points = new ArrayList<>(points.subList(0, 5));
            warnings.add("得分点超过 5 个，只保留前 5 个");
        }
        if (points.size() < 3) {
            warnings.add("得分点不足 3 个，请手动补充");
        }
        return points;
    }

    private String normalizeDifficulty(String raw, List<String> warnings) {
        String value = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (value.contains("advanced") || value.contains("进阶") || value.contains("困难")) {
            return "advanced";
        }
        if (value.contains("basic") || value.contains("基础") || value.contains("简单")) {
            return "basic";
        }
        if (StringUtils.hasText(value)) {
            warnings.add("未识别到难度，已默认基础，请确认");
        }
        return "basic";
    }

    private JsonNode readJson(String raw) {
        String cleaned = raw.trim();
        if (cleaned.startsWith("```")) {
            int firstLine = cleaned.indexOf('\n');
            cleaned = firstLine >= 0 ? cleaned.substring(firstLine + 1) : cleaned;
            if (cleaned.endsWith("```")) {
                cleaned = cleaned.substring(0, cleaned.length() - 3);
            }
        }
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start >= 0 && end > start) {
            cleaned = cleaned.substring(start, end + 1);
        }
        try {
            JsonNode node = objectMapper.readTree(cleaned);
            if (node == null || !node.isObject()) {
                throw new IllegalStateException("not an object");
            }
            return node;
        } catch (Exception ex) {
            log.warn("AI 题目识别结果无法解析: {}", ex.getMessage());
            throw BusinessException.unprocessable(ErrorCode.VALIDATION_ERROR,
                    "AI 返回结果无法解析，请重试或稍后再试");
        }
    }

    private List<Integer> lettersOf(JsonNode node) {
        String value = node == null || node.isNull() ? "" : node.toString();
        Matcher matcher = LETTERS.matcher(value);
        List<Integer> result = new ArrayList<>();
        while (matcher.find()) {
            result.add(Character.toUpperCase(matcher.group().charAt(0)) - 'A');
        }
        return result;
    }

    private boolean containsAny(String value, String... terms) {
        if (value == null) {
            return false;
        }
        String normalized = value.toLowerCase(Locale.ROOT);
        for (String term : terms) {
            if (normalized.contains(term.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? null : value.asText();
    }

    private String truncate(String value, int maxLength, String warning, List<String> warnings) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        warnings.add(warning);
        return value.substring(0, maxLength);
    }

    private record AnswerOutcome(String type, JsonNode answer) {
    }
}