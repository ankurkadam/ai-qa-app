package com.aiqa.service;

import com.aiqa.dto.AiConfigRequest;
import com.aiqa.dto.AiConfigResponse;
import com.aiqa.dto.AiTestConnectionResponse;
import com.aiqa.entity.AiConfig;
import com.aiqa.entity.User;
import com.aiqa.repository.AiConfigRepository;
import com.aiqa.repository.UserRepository;
import java.time.Instant;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

@Service
@RequiredArgsConstructor
public class AiConfigService {

    private static final Set<String> XAI_MODELS = Set.of("grok-3-mini", "grok-3", "grok-2");
    private static final Set<String> OPENAI_MODELS = Set.of("gpt-4o", "gpt-4o-mini", "gpt-3.5-turbo");
    private static final Set<String> OLLAMA_MODELS = Set.of("llama3.2", "llama3.1:8b", "phi3", "mistral");

    private final AiConfigRepository aiConfigRepository;
    private final UserRepository userRepository;
    private final AiProviderService aiProviderService;
    private final WebClient.Builder webClientBuilder;

    @Value("${ollama.base-url}")
    private String ollamaBaseUrl;

    @Transactional(readOnly = true)
    public Optional<AiConfigResponse> findConfig(UUID userId) {
        return aiConfigRepository.findByUser_Id(userId).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public AiConfigResponse getConfig(UUID userId) {
        return aiConfigRepository
                .findByUser_Id(userId)
                .map(this::toResponse)
                .orElseThrow(
                        () ->
                                new IllegalStateException(
                                        "AI is not configured yet. Open Settings and add your provider, model, and API key."));
    }

    @Transactional(readOnly = true)
    public AiConfig getConfigForAiCall(UUID userId) {
        return aiConfigRepository
                .findByUser_Id(userId)
                .orElseThrow(
                        () ->
                                new IllegalArgumentException(
                                        "Please configure your AI provider in Settings before chatting"));
    }

    @Transactional
    public AiConfigResponse saveConfig(UUID userId, AiConfigRequest req) {
        String provider = req.getProvider().trim().toUpperCase(Locale.ROOT);
        String model = req.getModel().trim();
        validateProviderModel(provider, model);

        User user =
                userRepository.findById(userId).orElseThrow(() -> new NoSuchElementException("User not found"));

        boolean needsKey = !"OLLAMA".equals(provider);
        Optional<AiConfig> existing = aiConfigRepository.findByUser_Id(userId);

        String apiKey = req.getApiKey() != null ? req.getApiKey().trim() : "";
        if (existing.isPresent() && (req.getApiKey() == null || req.getApiKey().isBlank())) {
            apiKey = existing.get().getApiKey();
        }
        if (existing.isPresent() && isLikelyMaskedOnly(apiKey)) {
            apiKey = existing.get().getApiKey();
        }
        if (needsKey && apiKey.isEmpty()) {
            throw new IllegalArgumentException("API key is required for provider " + provider);
        }

        Instant now = Instant.now();
        AiConfig entity;
        if (existing.isPresent()) {
            entity = existing.get();
            entity.setProvider(provider);
            entity.setModel(model);
            entity.setApiKey(apiKey);
            entity.setUpdatedAt(now);
        } else {
            entity =
                    AiConfig.builder()
                            .user(user)
                            .provider(provider)
                            .model(model)
                            .apiKey(apiKey)
                            .createdAt(now)
                            .updatedAt(now)
                            .build();
        }
        entity = aiConfigRepository.save(entity);
        return toResponse(entity);
    }

    public AiTestConnectionResponse testConnection(UUID userId) {
        try {
            AiConfig cfg = getConfigForAiCall(userId);
            String provider = cfg.getProvider().toUpperCase(Locale.ROOT);
            if ("OLLAMA".equals(provider)) {
                return testOllamaReachable();
            }
            String reply =
                    aiProviderService.generateResponse(
                            cfg,
                            "You are a helpful assistant.",
                            "Say hello in one sentence.");
            return AiTestConnectionResponse.builder().message(reply).success(true).build();
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            return AiTestConnectionResponse.builder().message(msg).success(false).build();
        }
    }

    private AiTestConnectionResponse testOllamaReachable() {
        String displayBase = AiProviderService.normalizeOllamaBase(ollamaBaseUrl);
        String tagsUrl = displayBase + "/api/tags";
        try {
            webClientBuilder
                    .build()
                    .get()
                    .uri(tagsUrl)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
            return AiTestConnectionResponse.builder()
                    .message("✅ Ollama is running and reachable")
                    .success(true)
                    .build();
        } catch (Exception e) {
            return AiTestConnectionResponse.builder()
                    .message(
                            "❌ Ollama is not reachable at "
                                    + displayBase
                                    + ". Make sure ollama serve is running")
                    .success(false)
                    .build();
        }
    }

    private void validateProviderModel(String provider, String model) {
        switch (provider) {
            case "XAI":
                if (!XAI_MODELS.contains(model)) {
                    throw new IllegalArgumentException("Invalid model for XAI: " + model);
                }
                break;
            case "OPENAI":
                if (!OPENAI_MODELS.contains(model)) {
                    throw new IllegalArgumentException("Invalid model for OPENAI: " + model);
                }
                break;
            case "OLLAMA":
                if (!OLLAMA_MODELS.contains(model)) {
                    throw new IllegalArgumentException("Invalid model for OLLAMA: " + model);
                }
                break;
            default:
                throw new IllegalArgumentException("Unknown provider: " + provider);
        }
    }

    private static boolean isLikelyMaskedOnly(String value) {
        return value.startsWith("sk-...") || (value.contains("...") && value.length() <= 20);
    }

    static String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return "—";
        }
        if (apiKey.length() <= 4) {
            return "sk-...****";
        }
        String last4 = apiKey.substring(apiKey.length() - 4);
        return "sk-..." + last4;
    }

    private AiConfigResponse toResponse(AiConfig c) {
        return AiConfigResponse.builder()
                .id(c.getId())
                .provider(c.getProvider())
                .model(c.getModel())
                .apiKeyMasked(maskApiKey(c.getApiKey()))
                .updatedAt(c.getUpdatedAt())
                .build();
    }
}
