package com.aiqa.service;

import com.aiqa.dto.FileUploadResponse;
import com.aiqa.entity.FileStatus;
import com.aiqa.entity.FileType;
import com.aiqa.entity.UploadedFile;
import com.aiqa.entity.User;
import com.aiqa.repository.UploadedFileRepository;
import com.aiqa.repository.UserRepository;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileUploadService {

    private final UploadedFileRepository uploadedFileRepository;
    private final UserRepository userRepository;
    private final LocalStorageService localStorageService;
    private final TextExtractionService textExtractionService;
    private final TranscriptionService transcriptionService;

    @Transactional
    public UploadedFile uploadFile(MultipartFile file, UUID userId) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is required");
        }
        FileType fileType = detectFileType(file.getContentType());
        User user = userRepository
                .findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        String relativePath = localStorageService.store(file, userId);
        Instant now = Instant.now();

        UploadedFile entity = UploadedFile.builder()
                .user(user)
                .originalFilename(safeOriginalFilename(file.getOriginalFilename()))
                .storagePath(relativePath)
                .contentType(file.getContentType())
                .sizeBytes(file.getSize())
                .fileType(fileType)
                .status(FileStatus.PROCESSING)
                .createdAt(now)
                .build();

        UploadedFile saved = uploadedFileRepository.save(entity);

        if (fileType == FileType.PDF) {
            Path absolutePath = localStorageService.resolveAbsolutePath(saved.getStoragePath());
            try {
                textExtractionService.extractAndChunk(saved, absolutePath);
                saved.setStatus(FileStatus.READY);
            } catch (Exception e) {
                log.error("Failed to extract or chunk PDF for uploaded file id={}", saved.getId(), e);
                saved.setStatus(FileStatus.FAILED);
            }
        } else if (fileType == FileType.AUDIO || fileType == FileType.VIDEO) {
            try {
                transcriptionService.transcribe(saved);
            } catch (Exception e) {
                log.warn("Transcription failed, continuing with mock: {}", e.getMessage());
            }
            saved.setStatus(FileStatus.READY);
        } else {
            saved.setStatus(FileStatus.READY);
        }

        return uploadedFileRepository.save(saved);
    }

    @Transactional(readOnly = true)
    public List<UploadedFile> getUserFiles(UUID userId) {
        return uploadedFileRepository.findByUserId(userId);
    }

    @Transactional
    public void deleteFile(UUID fileId, UUID userId) {
        UploadedFile uploaded =
                uploadedFileRepository
                        .findByIdAndUserId(fileId, userId)
                        .orElseThrow(() -> new NoSuchElementException("File not found"));
        localStorageService.delete(uploaded.getStoragePath());
        uploadedFileRepository.delete(uploaded);
    }

    public FileType detectFileType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            throw new IllegalArgumentException("Unsupported file type");
        }
        String ct = contentType.toLowerCase().trim();
        if ("application/pdf".equals(ct)) {
            return FileType.PDF;
        }
        if (ct.startsWith("audio/")) {
            return FileType.AUDIO;
        }
        if (ct.startsWith("video/")) {
            return FileType.VIDEO;
        }
        throw new IllegalArgumentException("Unsupported file type: " + contentType);
    }

    public static FileUploadResponse toResponse(UploadedFile f) {
        return FileUploadResponse.builder()
                .id(f.getId())
                .fileName(f.getOriginalFilename())
                .storagePath(f.getStoragePath())
                .fileType(f.getFileType())
                .fileSize(f.getSizeBytes())
                .status(f.getStatus())
                .createdAt(f.getCreatedAt())
                .build();
    }

    private static String safeOriginalFilename(String name) {
        if (name == null || name.isBlank()) {
            return "file";
        }
        String base = java.nio.file.Paths.get(name).getFileName().toString();
        return base.isBlank() ? "file" : base;
    }
}
