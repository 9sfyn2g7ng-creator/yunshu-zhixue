package com.yunshu.zhixue.modules.practice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.ai.OpenAiCompatibleClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PracticeAiGradingServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private OpenAiCompatibleClient aiClient;

    private PracticeAiGradingService service() {
        return new PracticeAiGradingService(objectMapper, aiClient,
                new PracticeScoringService(objectMapper));
    }

    private PracticeAiGradingService.ShortAnswerInput input(String answer) {
        return new PracticeAiGradingService.ShortAnswerInput(
                1L,
                "请说明列表和元组的区别。",
                "列表可变，元组不可变。",
                "[\"列表可变\",\"元组不可变\",\"适用场景不同\"]",
                answer);
    }

    @Test
    void usesAiScoreAndCoveredPoints() {
        when(aiClient.isEnabled()).thenReturn(true);
        when(aiClient.model()).thenReturn("test-model");
        when(aiClient.chat(anyString(), anyString(), anyInt(), anyDouble()))
                .thenReturn("""
                        {"results":[{"index":1,"score":85,"covered_points":[1,2],"comment":"概念回答准确，适用场景可再补充。"}]}
                        """);

        Map<Long, PracticeScoringService.GradeResult> results =
                service().gradeShortAnswers(List.of(input("列表可变，元组不可变，使用场景不同")));
        PracticeScoringService.GradeResult result = results.get(1L);

        assertThat(result.score()).isEqualByComparingTo(new BigDecimal("0.85"));
        assertThat(result.correct()).isFalse();
        assertThat(result.scorePointHits().get(0).path("hit").asBoolean()).isTrue();
        assertThat(result.scorePointHits().get(1).path("hit").asBoolean()).isTrue();
        assertThat(result.scorePointHits().get(2).path("hit").asBoolean()).isFalse();
        assertThat(result.comment()).isEqualTo("概念回答准确，适用场景可再补充。");
    }

    @Test
    void fallsBackToRuleWhenAiReturnsNull() {
        when(aiClient.isEnabled()).thenReturn(true);
        when(aiClient.chat(anyString(), anyString(), anyInt(), anyDouble())).thenReturn(null);

        PracticeScoringService.GradeResult result = service()
                .gradeShortAnswers(List.of(input("列表可变，元组不可变"))).get(1L);

        assertThat(result.score()).isEqualByComparingTo(new BigDecimal("0.67"));
        assertThat(result.correct()).isFalse();
        assertThat(result.comment()).contains("命中 2 / 3 个得分点");
    }

    @Test
    void fallsBackToRuleWhenAiResultIsUnparseable() {
        when(aiClient.isEnabled()).thenReturn(true);
        when(aiClient.chat(anyString(), anyString(), anyInt(), anyDouble()))
                .thenReturn("这不是 JSON");

        PracticeScoringService.GradeResult result = service()
                .gradeShortAnswers(List.of(input("列表可变，元组不可变"))).get(1L);

        assertThat(result.score()).isEqualByComparingTo(new BigDecimal("0.67"));
        assertThat(result.comment()).contains("命中 2 / 3 个得分点");
    }

    @Test
    void blankAnswerSkipsAi() {
        when(aiClient.isEnabled()).thenReturn(true);

        PracticeScoringService.GradeResult result = service()
                .gradeShortAnswers(List.of(input("   "))).get(1L);

        assertThat(result.score()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.correct()).isFalse();
        verify(aiClient, never()).chat(anyString(), anyString(), anyInt(), anyDouble());
    }

    @Test
    void aiDisabledUsesRule() {
        when(aiClient.isEnabled()).thenReturn(false);

        PracticeScoringService.GradeResult result = service()
                .gradeShortAnswers(List.of(input("列表可变，元组不可变"))).get(1L);

        assertThat(result.score()).isEqualByComparingTo(new BigDecimal("0.67"));
        verify(aiClient, never()).chat(anyString(), anyString(), anyInt(), anyDouble());
    }
}