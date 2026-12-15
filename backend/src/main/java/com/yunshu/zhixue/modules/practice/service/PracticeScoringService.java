package com.yunshu.zhixue.modules.practice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * 练习判分。
 *
 * <p>客观题按固定规则判分；简答题由 {@link PracticeAiGradingService} 优先调用 AI 判分，
 * AI 未启用、调用失败或返回不可解析时回退到本类的「得分点关键词命中」规则判分。</p>
 */
@Service
@RequiredArgsConstructor
public class PracticeScoringService {

    private static final BigDecimal MAX_SCORE = BigDecimal.ONE;
    private static final int MAX_SHORT_ANSWER = 5000;
    private static final Pattern POINT_SPLITTER =
            Pattern.compile("[\\s，,。；;、/|（）()\\[\\]【】:：]+");

    private final ObjectMapper objectMapper;

    public record GradeResult(
            BigDecimal score,
            Boolean correct,
            JsonNode scorePointHits,
            String comment
    ) {
    }

    /**
     * 校验并归一化作答。空作答返回 null。
     */
    public JsonNode normalizeAnswer(String type, String optionsJson, JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        int optionCount = optionCount(optionsJson);
        return switch (type) {
            case "judgment" -> {
                requireIntegral(value, 0, 1, "判断题答案只能是 0 或 1");
                yield value;
            }
            case "single" -> {
                requireIntegral(value, 0, Math.max(0, optionCount - 1), "单选题答案索引不合法");
                yield value;
            }
            case "multiple" -> {
                if (!value.isArray()) {
                    throw invalid("多选题答案必须是选项索引数组");
                }
                Set<Integer> unique = new TreeSet<>();
                for (JsonNode item : value) {
                    int index = requireIntegral(item, 0, Math.max(0, optionCount - 1),
                            "多选题答案索引不合法");
                    unique.add(index);
                }
                ArrayNode normalized = objectMapper.createArrayNode();
                unique.forEach(normalized::add);
                yield normalized.isEmpty() ? null : normalized;
            }
            case "short" -> {
                if (!value.isTextual()) {
                    throw invalid("简答题答案必须是文本");
                }
                String text = value.asText().trim();
                if (text.isEmpty()) {
                    yield null;
                }
                if (text.length() > MAX_SHORT_ANSWER) {
                    throw invalid("简答题答案不能超过 " + MAX_SHORT_ANSWER + " 字符");
                }
                yield objectMapper.getNodeFactory().textNode(text);
            }
            default -> throw invalid("未知题型");
        };
    }

    public boolean isUnanswered(JsonNode value) {
        return value == null || value.isNull()
                || (value.isTextual() && value.asText().isBlank())
                || (value.isArray() && value.isEmpty());
    }

    public GradeResult grade(String type, String answerJson, String scorePointsJson, JsonNode value) {
        if (isUnanswered(value)) {
            return new GradeResult(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), false, null, null);
        }
        JsonNode correct = readJson(answerJson);
        return switch (type) {
            case "judgment", "single" -> {
                boolean isCorrect = value.isNumber() && correct.isNumber()
                        && value.asInt() == correct.asInt();
                yield new GradeResult(isCorrect ? fullScore() : zeroScore(), isCorrect, null, null);
            }
            case "multiple" -> gradeMultiple(correct, value);
            case "short" -> gradeShort(scorePointsJson, value.asText());
            default -> new GradeResult(zeroScore(), false, null, null);
        };
    }

    private BigDecimal fullScore() {
        return MAX_SCORE.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal zeroScore() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    private GradeResult gradeMultiple(JsonNode correct, JsonNode value) {
        Set<Integer> correctSet = new TreeSet<>();
        if (correct.isArray()) {
            correct.forEach(node -> correctSet.add(node.asInt()));
        }
        Set<Integer> selected = new TreeSet<>();
        value.forEach(node -> selected.add(node.asInt()));

        if (correctSet.isEmpty() || selected.isEmpty()) {
            return new GradeResult(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), false, null, null);
        }
        for (Integer index : selected) {
            if (!correctSet.contains(index)) {
                return new GradeResult(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), false, null, null);
            }
        }
        BigDecimal score = BigDecimal.valueOf(selected.size())
                .divide(BigDecimal.valueOf(correctSet.size()), 2, RoundingMode.HALF_UP);
        boolean full = selected.size() == correctSet.size();
        return new GradeResult(score, full, null, null);
    }

    /**
     * 简答题规则判分：按得分点拆分关键词，命中任一关键片段即视为覆盖该得分点。
     * 这是 AI 判分接入前的确定性兜底，得分点与点评仍按契约返回。
     */
    private GradeResult gradeShort(String scorePointsJson, String answerText) {
        JsonNode pointsNode = readJson(scorePointsJson);
        List<String> points = new ArrayList<>();
        if (pointsNode.isArray()) {
            pointsNode.forEach(node -> {
                String point = node.asText("").trim();
                if (!point.isEmpty()) {
                    points.add(point);
                }
            });
        }
        if (points.isEmpty()) {
            return new GradeResult(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), false, null,
                    "该题未配置得分点，暂按 0 分处理。");
        }

        String normalizedAnswer = normalizeText(answerText);
        ArrayNode hits = objectMapper.createArrayNode();
        int hitCount = 0;
        List<String> missed = new ArrayList<>();
        for (String point : points) {
            boolean hit = matches(point, normalizedAnswer);
            ObjectNode item = hits.addObject();
            item.put("point", point);
            item.put("hit", hit);
            if (hit) {
                hitCount++;
            } else {
                missed.add(point);
            }
        }

        BigDecimal score = BigDecimal.valueOf(hitCount)
                .divide(BigDecimal.valueOf(points.size()), 2, RoundingMode.HALF_UP);
        String comment = hitCount == points.size()
                ? "回答覆盖了全部得分点。"
                : "命中 " + hitCount + " / " + points.size() + " 个得分点，建议补充："
                + String.join("；", missed);
        return new GradeResult(score, hitCount == points.size(), hits, comment);
    }

    private boolean matches(String point, String normalizedAnswer) {
        if (normalizedAnswer.contains(normalizeText(point))) {
            return true;
        }
        for (String segment : POINT_SPLITTER.split(point)) {
            String normalized = normalizeText(segment);
            if (normalized.length() >= 2 && normalizedAnswer.contains(normalized)) {
                return true;
            }
        }
        return false;
    }

    private String normalizeText(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    /**
     * 单题即时反馈中的正确答案展示值。
     */
    public String displayAnswer(String type, String optionsJson, String answerJson) {
        JsonNode answer = readJson(answerJson);
        JsonNode options = readJson(optionsJson);
        return switch (type) {
            case "judgment", "single" -> {
                int index = answer.asInt(-1);
                if (options.isArray() && index >= 0 && index < options.size()) {
                    yield options.get(index).asText();
                }
                yield String.valueOf(index);
            }
            case "multiple" -> {
                Set<Integer> indexes = new TreeSet<>();
                if (answer.isArray()) {
                    answer.forEach(node -> indexes.add(node.asInt()));
                }
                List<String> letters = new ArrayList<>();
                for (Integer index : indexes) {
                    letters.add(letter(index));
                }
                yield String.join("、", letters);
            }
            case "short" -> answer.isTextual() ? answer.asText() : "";
            default -> "";
        };
    }

    public String letter(int index) {
        if (index < 0 || index > 25) {
            return String.valueOf(index);
        }
        return String.valueOf((char) ('A' + index));
    }

    public JsonNode readJson(String json) {
        if (!StringUtils.hasText(json)) {
            return objectMapper.getNodeFactory().nullNode();
        }
        try {
            JsonNode node = objectMapper.readTree(json);
            return node == null ? objectMapper.getNodeFactory().nullNode() : node;
        } catch (JsonProcessingException e) {
            return objectMapper.getNodeFactory().nullNode();
        }
    }

    public String writeJson(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("JSON 序列化失败", e);
        }
    }

    private int optionCount(String optionsJson) {
        JsonNode options = readJson(optionsJson);
        return options.isArray() ? options.size() : 0;
    }

    private int requireIntegral(JsonNode value, int min, int max, String message) {
        if (!value.isIntegralNumber()) {
            throw invalid(message);
        }
        int index = value.asInt();
        if (index < min || index > max) {
            throw invalid(message);
        }
        return index;
    }

    private BusinessException invalid(String message) {
        return BusinessException.unprocessable(ErrorCode.PRACTICE_ANSWER_INVALID, message);
    }
}