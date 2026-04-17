package com.aiqa.service;

import com.aiqa.dto.ChatMessageResponse;
import com.aiqa.dto.ChatSessionResponse;
import com.aiqa.dto.CreateSessionRequest;
import com.aiqa.dto.TimestampDto;
import com.aiqa.entity.ChatSession;
import com.aiqa.entity.DocumentChunk;
import com.aiqa.entity.TranscriptSegment;
import com.aiqa.entity.UploadedFile;
import com.aiqa.entity.User;
import com.aiqa.repository.ChatMessageRepository;
import com.aiqa.repository.ChatSessionRepository;
import com.aiqa.repository.DocumentChunkRepository;
import com.aiqa.repository.TranscriptSegmentRepository;
import com.aiqa.repository.UploadedFileRepository;
import com.aiqa.repository.UserRepository;
import com.aiqa.entity.AiConfig;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class ChatService {

    public static final String ROLE_USER = "USER";
    public static final String ROLE_ASSISTANT = "ASSISTANT";

    private static final String SYSTEM_PROMPT =
            "You are a helpful assistant. Answer ONLY from the provided context. If referencing audio/video include timestamp in [start-end] format. If you cannot answer say Not found in document.";

    private static final int TOP_K = 5;

    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    private final UploadedFileRepository uploadedFileRepository;
    private final DocumentChunkRepository documentChunkRepository;
    private final TranscriptSegmentRepository transcriptSegmentRepository;
    private final AiConfigService aiConfigService;
    private final AiProviderService aiProviderService;
    private final ObjectMapper objectMapper;

    public ChatService(
            ChatSessionRepository chatSessionRepository,
            ChatMessageRepository chatMessageRepository,
            UserRepository userRepository,
            UploadedFileRepository uploadedFileRepository,
            DocumentChunkRepository documentChunkRepository,
            TranscriptSegmentRepository transcriptSegmentRepository,
            AiConfigService aiConfigService,
            AiProviderService aiProviderService,
            ObjectMapper objectMapper) {
        this.chatSessionRepository = chatSessionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.userRepository = userRepository;
        this.uploadedFileRepository = uploadedFileRepository;
        this.documentChunkRepository = documentChunkRepository;
        this.transcriptSegmentRepository = transcriptSegmentRepository;
        this.aiConfigService = aiConfigService;
        this.aiProviderService = aiProviderService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ChatSessionResponse createSession(UUID userId, CreateSessionRequest req) {
        User user =
                userRepository.findById(userId).orElseThrow(() -> new NoSuchElementException("User not found"));
        UploadedFile file = uploadedFileRepository
                .findByIdAndUserId(req.getFileId(), userId)
                .orElseThrow(() -> new NoSuchElementException("File not found"));
        String title = req.getTitle();
        if (title == null || title.isBlank()) {
            title = file.getOriginalFilename();
        }
        ChatSession session = ChatSession.builder()
                .user(user)
                .uploadedFile(file)
                .title(title)
                .createdAt(Instant.now())
                .build();
        session = chatSessionRepository.save(session);
        return toSessionResponse(session);
    }

    @Transactional(readOnly = true)
    public List<ChatSessionResponse> listSessions(UUID userId) {
        return chatSessionRepository.findByUser_IdOrderByCreatedAtDesc(userId).stream()
                .map(this::toSessionResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ChatMessageResponse chat(UUID sessionId, UUID userId, String userQuestion) {
        ChatSession session = chatSessionRepository
                .findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new NoSuchElementException("Session not found"));
        if (session.getUploadedFile() == null) {
            throw new NoSuchElementException("Session has no file");
        }
        UUID fileId = session.getUploadedFile().getId();

        Set<String> terms = tokenize(userQuestion);
        List<DocumentChunk> allChunks = documentChunkRepository.findByFileIdOrderByChunkIndex(fileId);
        List<DocumentChunk> topChunks = topByKeywordScore(allChunks, terms, TOP_K, DocumentChunk::getContent);

        List<TranscriptSegment> allSegments = transcriptSegmentRepository.findByTranscriptFileId(fileId);
        List<TranscriptSegment> topSegments = topByKeywordScore(allSegments, terms, TOP_K, TranscriptSegment::getText);

        StringBuilder context = new StringBuilder();
        if (!topChunks.isEmpty()) {
            context.append("### Document excerpts (PDF/text chunks)\n");
            for (int i = 0; i < topChunks.size(); i++) {
                context.append("[chunk ").append(i + 1).append("]\n");
                context.append(topChunks.get(i).getContent()).append("\n\n");
            }
        }
        if (!topSegments.isEmpty()) {
            context.append("### Transcript segments (audio/video)\n");
            for (TranscriptSegment seg : topSegments) {
                double start = seg.getStartTime() != null ? seg.getStartTime() : 0.0;
                double end = seg.getEndTime() != null ? seg.getEndTime() : 0.0;
                context.append("[").append(start).append("-").append(end).append("] ");
                context.append(seg.getText()).append("\n");
            }
        }
        if (context.isEmpty()) {
            context.append("(No matching context found for this question.)");
        }

        AiConfig aiConfig = aiConfigService.getConfigForAiCall(userId);
        String userPrompt = context + "\n### Question\n" + userQuestion;
        String answer = aiProviderService.generateResponse(aiConfig, SYSTEM_PROMPT, userPrompt);

        List<TimestampDto> matchedTimestamps = topSegments.stream()
                .map(
                        seg -> TimestampDto.builder()
                                .start(seg.getStartTime())
                                .end(seg.getEndTime())
                                .text(seg.getText())
                                .build())
                .collect(Collectors.toList());

        Instant now = Instant.now();
        com.aiqa.entity.ChatMessage userMsg = com.aiqa.entity.ChatMessage.builder()
                .session(session)
                .role(ROLE_USER)
                .content(userQuestion)
                .timestamps("[]")
                .createdAt(now)
                .build();
        chatMessageRepository.save(userMsg);

        // JSON string for msg_timestamps (JSONB): serialize List<TimestampDto> with Jackson before persist
        String assistantTsJson;
        try {
            assistantTsJson = objectMapper.writeValueAsString(matchedTimestamps);
        } catch (Exception e) {
            log.warn("Could not serialize timestamps", e);
            assistantTsJson = "[]";
        }
        com.aiqa.entity.ChatMessage assistantMsg = com.aiqa.entity.ChatMessage.builder()
                .session(session)
                .role(ROLE_ASSISTANT)
                .content(answer)
                .timestamps(assistantTsJson)
                .createdAt(now)
                .build();
        assistantMsg = chatMessageRepository.save(assistantMsg);

        return toMessageResponse(assistantMsg, matchedTimestamps);
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> getMessages(UUID sessionId, UUID userId) {
        chatSessionRepository
                .findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new NoSuchElementException("Session not found"));
        return chatMessageRepository.findBySessionIdOrderByCreatedAt(sessionId).stream()
                .map(m -> toMessageResponse(m, parseTimestampsJson(m.getTimestamps())))
                .collect(Collectors.toList());
    }

    private ChatSessionResponse toSessionResponse(ChatSession s) {
        return ChatSessionResponse.builder()
                .id(s.getId())
                .fileId(s.getFileId())
                .title(s.getTitle())
                .createdAt(s.getCreatedAt())
                .build();
    }

    private ChatMessageResponse toMessageResponse(com.aiqa.entity.ChatMessage m, List<TimestampDto> timestamps) {
        return ChatMessageResponse.builder()
                .id(m.getId())
                .role(m.getRole())
                .content(m.getContent())
                .timestamps(timestamps != null ? timestamps : List.of())
                .createdAt(m.getCreatedAt())
                .build();
    }

    private List<TimestampDto> parseTimestampsJson(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<TimestampDto>>() {});
        } catch (Exception e) {
            log.debug("Could not parse timestamps json: {}", json, e);
            return List.of();
        }
    }

    private static Set<String> tokenize(String question) {
        return java.util.Arrays.stream(question.toLowerCase().split("[^a-z0-9]+"))
                .filter(s -> s.length() > 1)
                .collect(Collectors.toSet());
    }

    private static int scoreText(String text, Set<String> terms) {
        if (text == null || terms.isEmpty()) {
            return 0;
        }
        String lower = text.toLowerCase();
        int score = 0;
        for (String t : terms) {
            if (lower.contains(t)) {
                score++;
            }
        }
        return score;
    }

    private <T> List<T> topByKeywordScore(List<T> items, Set<String> terms, int limit, java.util.function.Function<T, String> textFn) {
        if (items.isEmpty()) {
            return List.of();
        }
        List<T> scored =
                items.stream()
                        .filter(t -> scoreText(textFn.apply(t), terms) > 0)
                        .sorted(Comparator.comparingInt((T t) -> scoreText(textFn.apply(t), terms)).reversed())
                        .limit(limit)
                        .collect(Collectors.toList());
        if (!scored.isEmpty()) {
            return scored;
        }
        return items.stream().limit(limit).collect(Collectors.toList());
    }
}
