package com.aiqa.service;

import com.aiqa.dto.OllamaChatRequest;
import com.aiqa.dto.OllamaChatResponse;
import com.aiqa.dto.OllamaMessage;
import com.aiqa.entity.AiConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.ConnectException;
import java.util.List;
import java.util.Locale;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@Service
@Slf4j
public class AiProviderService {

    private static final String XAI_CHAT = "https://api.x.ai/v1/chat/completions";
    private static final String OPENAI_CHAT = "https://api.openai.com/v1/chat/completions";

    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;
    private final String ollamaBaseUrl;

    public AiProviderService(
            WebClient.Builder webClientBuilder,
            ObjectMapper objectMapper,
            @Value("${ollama.base-url}") String ollamaBaseUrl) {
        this.webClientBuilder = webClientBuilder;
        this.objectMapper = objectMapper;
        this.ollamaBaseUrl = ollamaBaseUrl;
    }

    public String generateResponse(AiConfig config, String systemPrompt, String userPrompt) {
        String provider = config.getProvider().toUpperCase(Locale.ROOT);
        try {
            return switch (provider) {
                case "XAI" -> callOpenAiCompatibleChat(
                        XAI_CHAT, config.getApiKey(), config.getModel(), systemPrompt, userPrompt);
                case "OPENAI" -> callOpenAiCompatibleChat(
                        OPENAI_CHAT, config.getApiKey(), config.getModel(), systemPrompt, userPrompt);
                case "OLLAMA" -> callOllamaChat(config.getModel(), systemPrompt, userPrompt);
                default -> throw new IllegalArgumentException("Unknown AI provider: " + config.getProvider());
            };
        } catch (WebClientResponseException e) {
            String detail = extractErrorBody(e.getResponseBodyAsString());
            log.warn("AI HTTP error: status={} body={}", e.getStatusCode(), detail);
            throw new RuntimeException(
                    "AI call failed: " + detail + ". Check your API key and model.", e);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(
                    "AI call failed: " + e.getMessage() + ". Check your API key and model.", e);
        }
    }

    private String ollamaChatUrl() {
        return normalizeOllamaBase(ollamaBaseUrl) + "/api/chat";
    }

    static String normalizeOllamaBase(String base) {
        if (base == null || base.isBlank()) {
            throw new IllegalStateException("ollama.base-url is not configured");
        }
        return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    private String callOpenAiCompatibleChat(
            String url, String apiKey, String model, String systemPrompt, String userPrompt)
            throws Exception {
        WebClient client = webClientBuilder.build();
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", model);
        ArrayNode messages = root.putArray("messages");
        messages.addObject().put("role", "system").put("content", systemPrompt);
        messages.addObject().put("role", "user").put("content", userPrompt);
        String body = objectMapper.writeValueAsString(root);

        String response =
                client.post()
                        .uri(url)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(body)
                        .retrieve()
                        .bodyToMono(String.class)
                        .block();
        return parseOpenAiStyleChatContent(response);
    }

    private String callOllamaChat(String model, String systemPrompt, String userPrompt) {
        OllamaChatRequest request =
                new OllamaChatRequest(
                        model,
                        List.of(
                                new OllamaMessage("system", systemPrompt),
                                new OllamaMessage("user", userPrompt)),
                        false);

        try {
            WebClient client = webClientBuilder.build();
            OllamaChatResponse response =
                    client.post()
                            .uri(ollamaChatUrl())
                            .contentType(MediaType.APPLICATION_JSON)
                            .bodyValue(request)
                            .retrieve()
                            .bodyToMono(OllamaChatResponse.class)
                            .block();

            if (response == null
                    || response.message() == null
                    || response.message().content() == null
                    || response.message().content().isBlank()) {
                throw new RuntimeException("Empty response from Ollama");
            }
            return response.message().content();
        } catch (WebClientRequestException e) {
            if (hasConnectExceptionCause(e)) {
                throw new RuntimeException("Ollama is not running. Please run: ollama serve", e);
            }
            throw e;
        } catch (RuntimeException e) {
            if (hasConnectExceptionCause(e)) {
                throw new RuntimeException("Ollama is not running. Please run: ollama serve", e);
            }
            throw e;
        }
    }

    private static boolean hasConnectExceptionCause(Throwable e) {
        Throwable t = e;
        while (t != null) {
            if (t instanceof ConnectException) {
                return true;
            }
            t = t.getCause();
        }
        return false;
    }

    private String parseOpenAiStyleChatContent(String json) throws Exception {
        if (json == null || json.isBlank()) {
            throw new RuntimeException("Empty AI response");
        }
        JsonNode root = objectMapper.readTree(json);
        JsonNode err = root.path("error");
        if (!err.isMissingNode() && !err.isNull()) {
            String em = err.path("message").asText(err.toString());
            throw new RuntimeException(em);
        }
        JsonNode choices = root.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            throw new RuntimeException("No choices in AI response");
        }
        String content = choices.get(0).path("message").path("content").asText("");
        if (content.isBlank()) {
            throw new RuntimeException("Empty assistant message");
        }
        return content;
    }

    private String extractErrorBody(String body) {
        if (body == null || body.isBlank()) {
            return "request failed";
        }
        try {
            JsonNode n = objectMapper.readTree(body);
            JsonNode err = n.path("error");
            if (!err.isMissingNode()) {
                return err.path("message").asText(err.toString());
            }
            return n.path("message").asText(body);
        } catch (Exception e) {
            return body.length() > 200 ? body.substring(0, 200) + "…" : body;
        }
    }
}
