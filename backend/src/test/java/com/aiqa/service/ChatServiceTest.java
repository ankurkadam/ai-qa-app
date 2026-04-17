package com.aiqa.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aiqa.dto.ChatMessageResponse;
import com.aiqa.dto.ChatSessionResponse;
import com.aiqa.dto.CreateSessionRequest;
import com.aiqa.entity.AiConfig;
import com.aiqa.entity.ChatSession;
import com.aiqa.entity.DocumentChunk;
import com.aiqa.entity.Transcript;
import com.aiqa.entity.TranscriptSegment;
import com.aiqa.entity.UploadedFile;
import com.aiqa.entity.User;
import com.aiqa.repository.ChatMessageRepository;
import com.aiqa.repository.ChatSessionRepository;
import com.aiqa.repository.DocumentChunkRepository;
import com.aiqa.repository.TranscriptSegmentRepository;
import com.aiqa.repository.UploadedFileRepository;
import com.aiqa.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private ChatSessionRepository chatSessionRepository;

    @Mock
    private ChatMessageRepository chatMessageRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UploadedFileRepository uploadedFileRepository;

    @Mock
    private DocumentChunkRepository documentChunkRepository;

    @Mock
    private TranscriptSegmentRepository transcriptSegmentRepository;

    @Mock
    private AiConfigService aiConfigService;

    @Mock
    private AiProviderService aiProviderService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private ChatService baseChatService;

    @BeforeEach
    void setUp() {
        baseChatService =
                new ChatService(
                        chatSessionRepository,
                        chatMessageRepository,
                        userRepository,
                        uploadedFileRepository,
                        documentChunkRepository,
                        transcriptSegmentRepository,
                        aiConfigService,
                        aiProviderService,
                        objectMapper);
    }

    @Test
    void createSession_success() {
        UUID userId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .email("a@b.com")
                .fullName("A")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        UploadedFile file = UploadedFile.builder()
                .id(fileId)
                .user(user)
                .originalFilename("doc.pdf")
                .storagePath("p")
                .contentType("application/pdf")
                .fileType(com.aiqa.entity.FileType.PDF)
                .status(com.aiqa.entity.FileStatus.READY)
                .createdAt(Instant.now())
                .build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(uploadedFileRepository.findByIdAndUserId(fileId, userId)).thenReturn(Optional.of(file));
        when(chatSessionRepository.save(any(ChatSession.class)))
                .thenAnswer(
                        inv -> {
                            ChatSession s = inv.getArgument(0);
                            if (s.getId() == null) {
                                s.setId(UUID.randomUUID());
                            }
                            return s;
                        });

        ChatSessionResponse response =
                baseChatService.createSession(
                        userId, CreateSessionRequest.builder().fileId(fileId).title("My chat").build());

        assertThat(response.getFileId()).isEqualTo(fileId);
        assertThat(response.getTitle()).isEqualTo("My chat");
        verify(chatSessionRepository).save(any(ChatSession.class));
    }

    @Test
    void chat_withPdfContext_savesUserAndAssistantMessages() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .email("a@b.com")
                .fullName("A")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        UploadedFile file = UploadedFile.builder()
                .id(fileId)
                .user(user)
                .originalFilename("doc.pdf")
                .storagePath("p")
                .contentType("application/pdf")
                .fileType(com.aiqa.entity.FileType.PDF)
                .status(com.aiqa.entity.FileStatus.READY)
                .createdAt(Instant.now())
                .build();
        ChatSession session = ChatSession.builder()
                .id(sessionId)
                .user(user)
                .uploadedFile(file)
                .title("t")
                .createdAt(Instant.now())
                .build();
        when(chatSessionRepository.findByIdAndUserId(sessionId, userId)).thenReturn(Optional.of(session));

        DocumentChunk c1 =
                DocumentChunk.builder()
                        .id(UUID.randomUUID())
                        .file(file)
                        .chunkIndex(0)
                        .content("machine learning overview text")
                        .createdAt(Instant.now())
                        .build();
        when(documentChunkRepository.findByFileIdOrderByChunkIndex(fileId)).thenReturn(List.of(c1));
        when(transcriptSegmentRepository.findByTranscriptFileId(fileId)).thenReturn(List.of());
        when(chatMessageRepository.save(any(com.aiqa.entity.ChatMessage.class)))
                .thenAnswer(
                        inv -> {
                            com.aiqa.entity.ChatMessage m = inv.getArgument(0);
                            if (m.getId() == null) {
                                m.setId(UUID.randomUUID());
                            }
                            return m;
                        });

        AiConfig cfg =
                AiConfig.builder()
                        .provider("OPENAI")
                        .model("gpt-4o")
                        .apiKey("secret")
                        .build();
        when(aiConfigService.getConfigForAiCall(userId)).thenReturn(cfg);
        when(aiProviderService.generateResponse(
                        org.mockito.ArgumentMatchers.eq(cfg),
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString()))
                .thenReturn("AI assistant reply based on context.");

        String question = "What about machine learning?";
        ChatMessageResponse reply = baseChatService.chat(sessionId, userId, question);

        assertThat(reply.getContent()).isEqualTo("AI assistant reply based on context.");
        assertThat(reply.getRole()).isEqualTo(ChatService.ROLE_ASSISTANT);
        ArgumentCaptor<com.aiqa.entity.ChatMessage> cap = ArgumentCaptor.forClass(com.aiqa.entity.ChatMessage.class);
        verify(chatMessageRepository, times(2)).save(cap.capture());
        assertThat(cap.getAllValues()).hasSize(2);
        assertThat(cap.getAllValues().get(0).getRole()).isEqualTo(ChatService.ROLE_USER);
        assertThat(cap.getAllValues().get(1).getRole()).isEqualTo(ChatService.ROLE_ASSISTANT);
    }

    @Test
    void chat_withTranscriptSegments_returnsTimestamps() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .email("a@b.com")
                .fullName("A")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        UploadedFile file = UploadedFile.builder()
                .id(fileId)
                .user(user)
                .originalFilename("a.mp3")
                .storagePath("p")
                .contentType("audio/mpeg")
                .fileType(com.aiqa.entity.FileType.AUDIO)
                .status(com.aiqa.entity.FileStatus.READY)
                .createdAt(Instant.now())
                .build();
        ChatSession session = ChatSession.builder()
                .id(sessionId)
                .user(user)
                .uploadedFile(file)
                .title("t")
                .createdAt(Instant.now())
                .build();
        when(chatSessionRepository.findByIdAndUserId(sessionId, userId)).thenReturn(Optional.of(session));
        when(documentChunkRepository.findByFileIdOrderByChunkIndex(fileId)).thenReturn(List.of());

        Transcript transcript =
                Transcript.builder()
                        .id(UUID.randomUUID())
                        .uploadedFile(file)
                        .fullText("full")
                        .createdAt(Instant.now())
                        .build();
        TranscriptSegment seg =
                TranscriptSegment.builder()
                        .id(UUID.randomUUID())
                        .transcript(transcript)
                        .segmentIndex(0)
                        .startTime(1.0)
                        .endTime(5.0)
                        .text("discussion about artificial intelligence topics")
                        .createdAt(Instant.now())
                        .build();
        when(transcriptSegmentRepository.findByTranscriptFileId(fileId)).thenReturn(List.of(seg));
        when(chatMessageRepository.save(any(com.aiqa.entity.ChatMessage.class)))
                .thenAnswer(
                        inv -> {
                            com.aiqa.entity.ChatMessage m = inv.getArgument(0);
                            if (m.getId() == null) {
                                m.setId(UUID.randomUUID());
                            }
                            return m;
                        });

        AiConfig cfg =
                AiConfig.builder()
                        .provider("XAI")
                        .model("grok-3-mini")
                        .apiKey("xai-test")
                        .build();
        when(aiConfigService.getConfigForAiCall(userId)).thenReturn(cfg);
        when(aiProviderService.generateResponse(
                        org.mockito.ArgumentMatchers.eq(cfg),
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString()))
                .thenReturn("AI reply with transcript context.");

        String question = "What about artificial intelligence?";
        ChatMessageResponse reply = baseChatService.chat(sessionId, userId, question);

        assertThat(reply.getContent()).isEqualTo("AI reply with transcript context.");
        assertThat(reply.getTimestamps()).hasSize(1);
        assertThat(reply.getTimestamps().get(0).getStart()).isEqualTo(1.0);
        assertThat(reply.getTimestamps().get(0).getEnd()).isEqualTo(5.0);
        assertThat(reply.getTimestamps().get(0).getText()).contains("artificial intelligence");
    }

    @Test
    void chat_unauthorizedSession_throws() {
        UUID sessionId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(chatSessionRepository.findByIdAndUserId(sessionId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> baseChatService.chat(sessionId, userId, "hi"))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void getMessages_success() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .email("a@b.com")
                .fullName("A")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        UploadedFile file = UploadedFile.builder()
                .id(fileId)
                .user(user)
                .originalFilename("doc.pdf")
                .storagePath("p")
                .contentType("application/pdf")
                .fileType(com.aiqa.entity.FileType.PDF)
                .status(com.aiqa.entity.FileStatus.READY)
                .createdAt(Instant.now())
                .build();
        ChatSession session = ChatSession.builder()
                .id(sessionId)
                .user(user)
                .uploadedFile(file)
                .title("t")
                .createdAt(Instant.now())
                .build();
        when(chatSessionRepository.findByIdAndUserId(sessionId, userId)).thenReturn(Optional.of(session));

        Instant t1 = Instant.parse("2025-01-01T10:00:00Z");
        Instant t2 = Instant.parse("2025-01-01T10:01:00Z");
        com.aiqa.entity.ChatMessage m1 =
                com.aiqa.entity.ChatMessage.builder()
                        .id(UUID.randomUUID())
                        .session(session)
                        .role(ChatService.ROLE_USER)
                        .content("hi")
                        .timestamps("[]")
                        .createdAt(t1)
                        .build();
        com.aiqa.entity.ChatMessage m2 =
                com.aiqa.entity.ChatMessage.builder()
                        .id(UUID.randomUUID())
                        .session(session)
                        .role(ChatService.ROLE_ASSISTANT)
                        .content("hello")
                        .timestamps("[]")
                        .createdAt(t2)
                        .build();
        when(chatMessageRepository.findBySessionIdOrderByCreatedAt(sessionId)).thenReturn(List.of(m1, m2));

        List<ChatMessageResponse> list = baseChatService.getMessages(sessionId, userId);

        assertThat(list).hasSize(2);
        assertThat(list.get(0).getRole()).isEqualTo(ChatService.ROLE_USER);
        assertThat(list.get(1).getRole()).isEqualTo(ChatService.ROLE_ASSISTANT);
        assertThat(list.get(0).getContent()).isEqualTo("hi");
        assertThat(list.get(1).getContent()).isEqualTo("hello");
        verify(chatMessageRepository).findBySessionIdOrderByCreatedAt(sessionId);
    }
}
