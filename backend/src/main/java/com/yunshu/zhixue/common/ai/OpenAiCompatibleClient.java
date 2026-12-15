package com.yunshu.zhixue.common.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.config.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * OpenAI 兼容的 Chat Completions 客户端。
 *
 * <p>密钥只从环境变量注入，不写日志、不回显；调用失败返回 null，由上层回退到规则实现。</p>
 */
@Slf4j
@Service
public class OpenAiCompatibleClient {

    private final AppProperties.Ai config;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public OpenAiCompatibleClient(AppProperties properties, ObjectMapper objectMapper) {
        this.config = properties.getAi();
        this.objectMapper = objectMapper;
        this.restClient = isConfigured() ? buildClient() : null;
    }

    private boolean isConfigured() {
        return config.isEnabled()
                && StringUtils.hasText(config.getBaseUrl())
                && StringUtils.hasText(config.getApiKey())
                && StringUtils.hasText(config.getModel());
    }

    public boolean isEnabled() {
        return isConfigured();
    }

    public String model() {
        return config.getModel();
    }

    public String visionModel() {
        return StringUtils.hasText(config.getVisionModel())
                ? config.getVisionModel()
                : config.getModel();
    }

    public boolean isVisionEnabled() {
        return isConfigured() && StringUtils.hasText(visionModel());
    }

    /**
     * @return 模型文本；未启用或调用失败返回 null。
     */
    public String chat(String systemPrompt, String userPrompt, int maxTokens, double temperature) {
        if (!isConfigured() || restClient == null) {
            return null;
        }
        Map<String, Object> body = Map.of(
                "model", config.getModel(),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)),
                "max_tokens", maxTokens,
                "temperature", temperature);
        return postChat(body, config.getModel());
    }

    /**
     * 读取题目截图：使用视觉模型，图片以 data URL 传入。
     *
     * @return 模型文本；视觉模型未启用或调用失败返回 null。
     */
    public String chatWithImage(String systemPrompt, String userPrompt, String imageDataUrl,
                                int maxTokens, double temperature) {
        if (!isVisionEnabled() || restClient == null) {
            return null;
        }
        List<Map<String, Object>> content = List.of(
                Map.of("type", "text", "text", userPrompt),
                Map.of("type", "image_url", "image_url", Map.of("url", imageDataUrl)));
        Map<String, Object> body = Map.of(
                "model", visionModel(),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", content)),
                "max_tokens", maxTokens,
                "temperature", temperature);
        return postChat(body, visionModel());
    }

    private String postChat(Map<String, Object> body, String modelForLog) {
        try {
            String raw = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            if (!StringUtils.hasText(raw)) {
                return null;
            }
            JsonNode root = objectMapper.readTree(raw);
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            return content.isTextual() && StringUtils.hasText(content.asText())
                    ? content.asText().trim() : null;
        } catch (Exception ex) {
            log.warn("AI 调用失败 model={} reason={}", modelForLog, ex.getMessage());
            return null;
        }
    }

    private RestClient buildClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout((int) Math.min(Integer.MAX_VALUE, config.getTimeout().toMillis()));
        return RestClient.builder()
                .baseUrl(config.getBaseUrl())
                .requestFactory(factory)
                .defaultHeader("Authorization", "Bearer " + config.getApiKey())
                .build();
    }
}