package com.aiqa.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.aiqa.entity.FileStatus;
import com.aiqa.entity.FileType;
import com.aiqa.entity.UploadedFile;
import com.aiqa.entity.User;
import com.aiqa.repository.DocumentChunkRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TextExtractionServiceTest {

    @Mock
    private DocumentChunkRepository documentChunkRepository;

    private TextExtractionService textExtractionService;

    @BeforeEach
    void setUp() {
        textExtractionService = new TextExtractionService(documentChunkRepository);
    }

    @Test
    void chunkText_longText() {
        int chunkSize = 1000;
        int overlap = 200;
        String text = "A".repeat(2500);

        List<String> chunks = textExtractionService.chunkText(text, chunkSize, overlap);

        assertThat(chunks).hasSize(3);
        assertThat(chunks.get(0)).hasSize(1000);
        assertThat(chunks.get(1)).hasSize(1000);
        assertThat(chunks.get(2)).hasSize(900);
        String tailOfFirst = chunks.get(0).substring(chunkSize - overlap);
        String headOfSecond = chunks.get(1).substring(0, overlap);
        assertThat(tailOfFirst).isEqualTo(headOfSecond);
    }

    @Test
    void chunkText_shortText() {
        String text = "short";

        List<String> chunks = textExtractionService.chunkText(text, 1000, 200);

        assertThat(chunks).containsExactly("short");
    }

    @Test
    void chunkText_emptyText() {
        assertThat(textExtractionService.chunkText("", 1000, 200)).isEmpty();
        assertThat(textExtractionService.chunkText(null, 1000, 200)).isEmpty();
    }

    @Test
    void extractAndChunk_success(@TempDir Path tempDir) throws Exception {
        Path filePath = tempDir.resolve("plain.txt");
        Files.writeString(filePath, "x".repeat(3000));

        UUID fileId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .email("u@example.com")
                .fullName("U")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        UploadedFile file = UploadedFile.builder()
                .id(fileId)
                .user(user)
                .originalFilename("doc.pdf")
                .storagePath(userId + "/x.pdf")
                .contentType("application/pdf")
                .sizeBytes(3000L)
                .fileType(FileType.PDF)
                .status(FileStatus.PROCESSING)
                .createdAt(Instant.now())
                .build();

        textExtractionService.extractAndChunk(file, filePath);

        verify(documentChunkRepository).deleteByFileId(fileId);
        verify(documentChunkRepository, times(4)).save(any());
    }
}
