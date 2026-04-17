package com.aiqa.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aiqa.entity.FileStatus;
import com.aiqa.entity.FileType;
import com.aiqa.entity.UploadedFile;
import com.aiqa.entity.User;
import com.aiqa.repository.DocumentChunkRepository;
import com.aiqa.repository.UploadedFileRepository;
import com.aiqa.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
class FileUploadServiceTest {

    @TempDir
    Path uploadDir;

    @Mock
    private UploadedFileRepository uploadedFileRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private DocumentChunkRepository documentChunkRepository;

    @Mock
    private TranscriptionService transcriptionService;

    private final AtomicInteger extractAndChunkCalls = new AtomicInteger();

    private LocalStorageService localStorageService;
    private FileUploadService fileUploadService;

    @BeforeEach
    void setUp() {
        extractAndChunkCalls.set(0);
        localStorageService = new LocalStorageService(uploadDir.toAbsolutePath().toString());
        TextExtractionService textExtractionService =
                new TextExtractionService(documentChunkRepository) {
                    @Override
                    public void extractAndChunk(UploadedFile file, Path filePath) {
                        extractAndChunkCalls.incrementAndGet();
                    }
                };
        fileUploadService =
                new FileUploadService(
                        uploadedFileRepository,
                        userRepository,
                        localStorageService,
                        textExtractionService,
                        transcriptionService);
    }

    @Test
    void uploadFile_pdf_success() {
        uploadSuccessForContentType("application/pdf", "doc.pdf", FileType.PDF);
    }

    @Test
    void uploadFile_audio_success() {
        uploadSuccessForContentType("audio/mpeg", "song.mp3", FileType.AUDIO);
    }

    @Test
    void uploadFile_video_success() {
        uploadSuccessForContentType("video/mp4", "clip.mp4", FileType.VIDEO);
    }

    private void uploadSuccessForContentType(String contentType, String filename, FileType expectedType) {
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .email("u@example.com")
                .fullName("U")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        MultipartFile file = new MockMultipartFile(
                "file", filename, contentType, "payload".getBytes(StandardCharsets.UTF_8));

        when(uploadedFileRepository.save(any(UploadedFile.class)))
                .thenAnswer(
                        inv -> {
                            UploadedFile u = inv.getArgument(0);
                            if (u.getId() == null) {
                                u.setId(UUID.randomUUID());
                            }
                            return u;
                        });

        UploadedFile result = fileUploadService.uploadFile(file, userId);

        assertThat(result.getFileType()).isEqualTo(expectedType);
        assertThat(result.getStatus()).isEqualTo(FileStatus.READY);
        verify(uploadedFileRepository, times(2)).save(any(UploadedFile.class));
        assertThat(Files.exists(uploadDir.resolve(result.getStoragePath()))).isTrue();
        if (expectedType == FileType.PDF) {
            assertThat(extractAndChunkCalls.get()).isEqualTo(1);
            verify(transcriptionService, never()).transcribe(any());
        } else if (expectedType == FileType.AUDIO || expectedType == FileType.VIDEO) {
            verify(transcriptionService).transcribe(any());
            assertThat(extractAndChunkCalls.get()).isZero();
        } else {
            assertThat(extractAndChunkCalls.get()).isZero();
            verify(transcriptionService, never()).transcribe(any());
        }
    }

    @Test
    void getUserFiles_success() {
        UUID userId = UUID.randomUUID();
        UploadedFile f =
                UploadedFile.builder()
                        .id(UUID.randomUUID())
                        .user(User.builder()
                                .id(userId)
                                .email("u@example.com")
                                .fullName("U")
                                .createdAt(Instant.now())
                                .updatedAt(Instant.now())
                                .build())
                        .originalFilename("a.pdf")
                        .storagePath("p")
                        .contentType("application/pdf")
                        .fileType(FileType.PDF)
                        .status(FileStatus.READY)
                        .createdAt(Instant.now())
                        .build();
        when(uploadedFileRepository.findByUserId(userId)).thenReturn(List.of(f));

        List<UploadedFile> files = fileUploadService.getUserFiles(userId);

        assertThat(files).hasSize(1);
        assertThat(files.get(0).getOriginalFilename()).isEqualTo("a.pdf");
        verify(uploadedFileRepository).findByUserId(userId);
    }

    @Test
    void deleteFile_success() throws Exception {
        UUID fileId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        String relative = userId + "/stored.pdf";
        Files.createDirectories(uploadDir.resolve(userId.toString()));
        Files.writeString(uploadDir.resolve(relative), "x");

        User user = User.builder()
                .id(userId)
                .email("u@example.com")
                .fullName("U")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        UploadedFile uploaded = UploadedFile.builder()
                .id(fileId)
                .user(user)
                .originalFilename("stored.pdf")
                .storagePath(relative)
                .contentType("application/pdf")
                .sizeBytes(1L)
                .fileType(FileType.PDF)
                .status(FileStatus.READY)
                .createdAt(Instant.now())
                .build();
        when(uploadedFileRepository.findByIdAndUserId(fileId, userId)).thenReturn(Optional.of(uploaded));

        fileUploadService.deleteFile(fileId, userId);

        verify(uploadedFileRepository).delete(uploaded);
        assertThat(Files.exists(uploadDir.resolve(relative))).isFalse();
    }

    @Test
    void deleteFile_notFound() {
        UUID fileId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(uploadedFileRepository.findByIdAndUserId(fileId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> fileUploadService.deleteFile(fileId, userId))
                .isInstanceOf(java.util.NoSuchElementException.class)
                .hasMessageContaining("File not found");
    }

    @Test
    void detectFileType_invalid_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> fileUploadService.detectFileType("image/png"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported");
    }
}
