package com.aiqa.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aiqa.dto.SummaryResponse;
import com.aiqa.entity.AiConfig;
import com.aiqa.entity.DocumentChunk;
import com.aiqa.entity.FileStatus;
import com.aiqa.entity.FileType;
import com.aiqa.entity.Transcript;
import com.aiqa.entity.UploadedFile;
import com.aiqa.entity.User;
import com.aiqa.repository.DocumentChunkRepository;
import com.aiqa.repository.TranscriptRepository;
import com.aiqa.repository.TranscriptSegmentRepository;
import com.aiqa.repository.UploadedFileRepository;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SummaryServiceTest {

    @Mock
    private UploadedFileRepository uploadedFileRepository;

    @Mock
    private DocumentChunkRepository documentChunkRepository;

    @Mock
    private TranscriptRepository transcriptRepository;

    @Mock
    private TranscriptSegmentRepository transcriptSegmentRepository;

    @Mock
    private AiConfigService aiConfigService;

    @Mock
    private AiProviderService aiProviderService;

    @InjectMocks
    private SummaryService summaryService;

    @Test
    void generateSummary_pdf() {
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
                .fileType(FileType.PDF)
                .status(FileStatus.READY)
                .createdAt(Instant.now())
                .build();
        when(uploadedFileRepository.findByIdAndUserId(fileId, userId)).thenReturn(Optional.of(file));
        DocumentChunk c1 =
                DocumentChunk.builder()
                        .id(UUID.randomUUID())
                        .file(file)
                        .chunkIndex(0)
                        .content("alpha")
                        .createdAt(Instant.now())
                        .build();
        when(documentChunkRepository.findByFileIdOrderByChunkIndex(fileId)).thenReturn(List.of(c1));

        AiConfig cfg = AiConfig.builder().provider("OPENAI").model("gpt-4o").apiKey("k").build();
        when(aiConfigService.getConfigForAiCall(userId)).thenReturn(cfg);
        when(aiProviderService.generateResponse(eq(cfg), anyString(), anyString()))
                .thenReturn("• Point one\n• Point two");

        SummaryResponse response = summaryService.generateSummary(fileId, userId);

        assertThat(response.getFileId()).isEqualTo(fileId);
        assertThat(response.getFileName()).isEqualTo("doc.pdf");
        assertThat(response.getSummary()).contains("Point one");
        assertThat(response.getCreatedAt()).isNotNull();
        verify(documentChunkRepository).findByFileIdOrderByChunkIndex(fileId);
    }

    @Test
    void generateSummary_audio() {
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
                .originalFilename("a.mp3")
                .storagePath("p")
                .contentType("audio/mpeg")
                .fileType(FileType.AUDIO)
                .status(FileStatus.READY)
                .createdAt(Instant.now())
                .build();
        Transcript tr =
                Transcript.builder()
                        .id(UUID.randomUUID())
                        .uploadedFile(file)
                        .fullText("spoken content here")
                        .createdAt(Instant.now())
                        .build();
        when(uploadedFileRepository.findByIdAndUserId(fileId, userId)).thenReturn(Optional.of(file));
        when(transcriptRepository.findByFileId(fileId)).thenReturn(Optional.of(tr));

        AiConfig cfg = AiConfig.builder().provider("XAI").model("grok-3-mini").apiKey("k").build();
        when(aiConfigService.getConfigForAiCall(userId)).thenReturn(cfg);
        when(aiProviderService.generateResponse(eq(cfg), anyString(), anyString())).thenReturn("• Audio summary");

        SummaryResponse response = summaryService.generateSummary(fileId, userId);

        assertThat(response.getSummary()).contains("Audio summary");
        verify(transcriptRepository).findByFileId(fileId);
    }

    @Test
    void generateSummary_fileNotFound() {
        UUID fileId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(uploadedFileRepository.findByIdAndUserId(fileId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> summaryService.generateSummary(fileId, userId))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("File not found");
    }

    @Test
    void generateSummary_noChunks() {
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
                .originalFilename("empty.pdf")
                .storagePath("p")
                .contentType("application/pdf")
                .fileType(FileType.PDF)
                .status(FileStatus.READY)
                .createdAt(Instant.now())
                .build();
        when(uploadedFileRepository.findByIdAndUserId(fileId, userId)).thenReturn(Optional.of(file));
        when(documentChunkRepository.findByFileIdOrderByChunkIndex(fileId)).thenReturn(List.of());

        AiConfig cfg = AiConfig.builder().provider("OPENAI").model("gpt-4o-mini").apiKey("k").build();
        when(aiConfigService.getConfigForAiCall(userId)).thenReturn(cfg);
        when(aiProviderService.generateResponse(eq(cfg), anyString(), anyString())).thenReturn("• Empty doc note");

        SummaryResponse response = summaryService.generateSummary(fileId, userId);

        assertThat(response.getSummary()).contains("Empty doc");
        verify(documentChunkRepository).findByFileIdOrderByChunkIndex(fileId);
    }
}
