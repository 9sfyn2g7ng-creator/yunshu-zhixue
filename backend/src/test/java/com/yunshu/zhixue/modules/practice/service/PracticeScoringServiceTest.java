package com.yunshu.zhixue.modules.practice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PracticeScoringServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final PracticeScoringService service = new PracticeScoringService(objectMapper);

    @Test
    void singleAnswerWrongScoresZero() {
        PracticeScoringService.GradeResult result = service.grade("single", "1",
                null, objectMapper.getNodeFactory().numberNode(0));

        assertThat(result.correct()).isFalse();
        assertThat(result.score()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void judgmentAnswerCorrectScoresFull() {
        PracticeScoringService.GradeResult result = service.grade("judgment", "1",
                null, objectMapper.getNodeFactory().numberNode(1));

        assertThat(result.correct()).isTrue();
        assertThat(result.score()).isEqualByComparingTo(BigDecimal.ONE);
    }

    @Test
    void multipleAnswerWithMissingOptionGetsPartialScore() {
        PracticeScoringService.GradeResult result = service.grade("multiple", "[0,1,2]",
                null, objectMapper.getNodeFactory().arrayNode().add(0).add(1));

        assertThat(result.correct()).isFalse();
        assertThat(result.score()).isEqualByComparingTo(new BigDecimal("0.67"));
    }

    @Test
    void multipleAnswerWithWrongOptionScoresZero() {
        PracticeScoringService.GradeResult result = service.grade("multiple", "[0,1,2]",
                null, objectMapper.getNodeFactory().arrayNode().add(0).add(3));

        assertThat(result.correct()).isFalse();
        assertThat(result.score()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shortAnswerScoresByHitPoints() {
        PracticeScoringService.GradeResult result = service.grade("short", "参考答案",
                "[\"列表可变\",\"元组不可变\",\"适用场景不同\"]",
                objectMapper.getNodeFactory().textNode("列表可变，元组不可变"));

        assertThat(result.correct()).isFalse();
        assertThat(result.score()).isEqualByComparingTo(new BigDecimal("0.67"));
        assertThat(result.scorePointHits().size()).isEqualTo(3);
    }

    @Test
    void normalizeMultipleDeduplicatesIndexes() {
        JsonNode normalized = service.normalizeAnswer("multiple", "[\"A\",\"B\",\"C\"]",
                objectMapper.getNodeFactory().arrayNode().add(2).add(0).add(2));

        assertThat(normalized.isArray()).isTrue();
        assertThat(normalized).hasSize(2);
        assertThat(normalized.get(0).asInt()).isEqualTo(0);
        assertThat(normalized.get(1).asInt()).isEqualTo(2);
    }

    @Test
    void blankShortAnswerIsTreatedAsUnanswered() {
        JsonNode normalized = service.normalizeAnswer("short", null,
                objectMapper.getNodeFactory().textNode("   "));

        assertThat(normalized).isNull();
    }
}