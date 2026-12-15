package com.yunshu.zhixue.modules.question.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.IntNode;
import com.fasterxml.jackson.databind.node.TextNode;
import com.yunshu.zhixue.common.api.ErrorDetail;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * 刷题 / 面试题字段校验与 JSON 归一化。表单与 Excel 导入共用，保证两处规则一致。
 */
@Service
@RequiredArgsConstructor
public class QuestionFieldValidator {

    private static final int MAX_TEXT = 5000;
    private static final int MAX_OPTION = 500;
    private static final int MAX_SCORE_POINT = 500;
    private static final Set<String> DIFFICULTIES = Set.of("basic", "advanced");

    private final ObjectMapper objectMapper;

    public NormalizedPractice validatePractice(String type, String stem, JsonNode options,
                                               JsonNode answer, String explanation,
                                               String difficulty, JsonNode scorePoints) {
        String normalizedType = normalizeType(type);
        String normalizedStem = requireText(stem, "stem", "题干不能为空", MAX_TEXT);
        String normalizedDifficulty = normalizeDifficulty(difficulty);
        String normalizedExplanation = optionalText(explanation, "explanation", MAX_TEXT);

        List<String> optionList = switch (normalizedType) {
            case "short" -> {
                if (options != null && !options.isNull() && !(options.isArray() && options.isEmpty())) {
                    fail("options", "简答题不需要选项");
                }
                yield null;
            }
            case "judgment" -> {
                List<String> provided = readStringArray(options, "options", "选项格式不正确");
                if (provided == null) {
                    yield List.of("正确", "错误");
                }
                if (provided.size() != 2) {
                    fail("options", "判断题必须包含两个选项");
                }
                yield List.of(requireText(provided.get(0), "options", "选项不能为空", MAX_OPTION),
                        requireText(provided.get(1), "options", "选项不能为空", MAX_OPTION));
            }
            default -> {
                List<String> provided = readStringArray(options, "options", "选项格式不正确");
                if (provided == null || provided.size() < 2 || provided.size() > 8) {
                    fail("options", "单选题 / 多选题需要 2-8 个选项");
                }
                yield provided.stream()
                        .map(item -> requireText(item, "options", "选项不能为空", MAX_OPTION))
                        .toList();
            }
        };

        JsonNode normalizedAnswer = switch (normalizedType) {
            case "judgment" -> new IntNode(normalizeJudgmentAnswer(answer));
            case "single" -> new IntNode(normalizeSingleAnswer(answer, optionList.size()));
            case "multiple" -> normalizeMultipleAnswer(answer, optionList.size());
            case "short" -> new TextNode(requireText(answer == null ? null : answer.asText(),
                    "answer", "请输入简答参考答案", MAX_TEXT));
            default -> throw new IllegalStateException("Unexpected type: " + normalizedType);
        };

        List<String> points = null;
        if ("short".equals(normalizedType)) {
            points = readStringArray(scorePoints, "score_points", "得分点格式不正确");
            if (points == null || points.size() < 3 || points.size() > 5) {
                fail("score_points", "简答题需要 3-5 个得分点");
            }
            points = points.stream()
                    .map(item -> requireText(item, "score_points", "得分点不能为空", MAX_SCORE_POINT))
                    .toList();
        } else if (scorePoints != null && !scorePoints.isNull()
                && !(scorePoints.isArray() && scorePoints.isEmpty())) {
            fail("score_points", "只有简答题需要配置得分点");
        }

        return new NormalizedPractice(
                normalizedType,
                normalizedStem,
                writeJson(optionList == null ? null : objectMapper.valueToTree(optionList)),
                writeJson(normalizedAnswer),
                normalizedExplanation,
                normalizedDifficulty,
                points == null ? null : writeJson(objectMapper.valueToTree(points)));
    }

    public NormalizedInterview validateInterview(String position, String difficulty, String round,
                                                 String questionText, String referenceAnswer,
                                                 String followUpHint) {
        return new NormalizedInterview(
                requireText(position, "position", "岗位不能为空", 100),
                normalizeDifficulty(difficulty),
                requireText(round, "round", "轮次不能为空", 20),
                requireText(questionText, "question_text", "题目不能为空", MAX_TEXT),
                requireText(referenceAnswer, "reference_answer", "参考答案不能为空", MAX_TEXT),
                optionalText(followUpHint, "follow_up_hint", 2000));
    }

    public String normalizeType(String type) {
        String value = type == null ? "" : type.trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "judgment", "判断", "判断题" -> "judgment";
            case "single", "单选", "单选题" -> "single";
            case "multiple", "多选", "多选题" -> "multiple";
            case "short", "简答", "简答题" -> "short";
            default -> throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "题型只能是判断 / 单选 / 多选 / 简答");
        };
    }

    public String normalizeDifficulty(String difficulty) {
        String value = difficulty == null ? "" : difficulty.trim().toLowerCase(Locale.ROOT);
        if ("基础".equals(value)) {
            value = "basic";
        } else if ("进阶".equals(value)) {
            value = "advanced";
        }
        if (!DIFFICULTIES.contains(value)) {
            fail("difficulty", "难度只能是基础或进阶");
        }
        return value;
    }

    private int normalizeJudgmentAnswer(JsonNode answer) {
        if (answer == null || answer.isNull()) {
            fail("answer", "请选择判断题答案");
        }
        if (answer.isIntegralNumber()) {
            int value = answer.asInt();
            if (value == 0 || value == 1) {
                return value;
            }
        }
        String text = answer.asText("").trim().toLowerCase(Locale.ROOT);
        if (List.of("1", "正确", "对", "true", "是").contains(text)) {
            return 1;
        }
        if (List.of("0", "错误", "错", "false", "否").contains(text)) {
            return 0;
        }
        fail("answer", "判断题答案只能是正确或错误");
        return 0;
    }

    private int normalizeSingleAnswer(JsonNode answer, int optionCount) {
        if (answer == null || answer.isNull()) {
            fail("answer", "请选择单选题答案");
        }
        int index;
        if (answer.isIntegralNumber()) {
            index = answer.asInt();
        } else {
            index = parseIndex(answer.asText(""));
        }
        if (index < 0 || index >= optionCount) {
            fail("answer", "单选题答案超出选项范围");
        }
        return index;
    }

    private ArrayNode normalizeMultipleAnswer(JsonNode answer, int optionCount) {
        if (answer == null || answer.isNull()) {
            fail("answer", "请选择多选题答案");
        }
        TreeSet<Integer> values = new TreeSet<>();
        if (answer.isArray()) {
            for (JsonNode item : answer) {
                values.add(item.isIntegralNumber() ? item.asInt() : parseIndex(item.asText("")));
            }
        } else {
            for (String part : answer.asText("").split("[,，、\\s]+")) {
                if (!part.isBlank()) {
                    values.add(parseIndex(part));
                }
            }
        }
        if (values.size() < 2) {
            fail("answer", "多选题至少选择两个答案");
        }
        ArrayNode result = objectMapper.createArrayNode();
        for (Integer value : values) {
            if (value < 0 || value >= optionCount) {
                fail("answer", "多选题答案超出选项范围");
            }
            result.add(value);
        }
        return result;
    }

    private int parseIndex(String value) {
        String text = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (text.length() == 1 && text.charAt(0) >= 'A' && text.charAt(0) <= 'H') {
            return text.charAt(0) - 'A';
        }
        try {
            int number = Integer.parseInt(text);
            return number - 1;
        } catch (NumberFormatException ex) {
            fail("answer", "答案请使用选项字母（如 A / A,C）");
            return -1;
        }
    }

    private List<String> readStringArray(JsonNode node, String field, String message) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (!node.isArray()) {
            fail(field, message);
        }
        List<String> values = new ArrayList<>();
        for (JsonNode item : node) {
            if (!item.isTextual()) {
                fail(field, message);
            }
            values.add(item.asText());
        }
        return values;
    }

    private String requireText(String value, String field, String message, int maxLength) {
        if (!StringUtils.hasText(value)) {
            fail(field, message);
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            fail(field, message.replace("不能为空", "不能超过 " + maxLength + " 字符"));
        }
        return trimmed;
    }

    private String optionalText(String value, String field, int maxLength) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            fail(field, "内容不能超过 " + maxLength + " 字符");
        }
        return trimmed;
    }

    private String writeJson(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(node);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("题目 JSON 序列化失败", ex);
        }
    }

    private void fail(String field, String message) {
        throw new BusinessException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST,
                message, List.of(new ErrorDetail(field, message)));
    }

    public record NormalizedPractice(
            String type,
            String stem,
            String optionsJson,
            String answerJson,
            String explanation,
            String difficulty,
            String scorePointsJson
    ) {
    }

    public record NormalizedInterview(
            String position,
            String difficulty,
            String round,
            String questionText,
            String referenceAnswer,
            String followUpHint
    ) {
    }
}