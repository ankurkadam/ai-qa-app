package com.aiqa.dto;

import com.aiqa.entity.FileStatus;
import com.aiqa.entity.FileType;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileUploadResponse {

    private UUID id;
    private String fileName;
    /** Relative path under the upload root; use with {@code /uploads/...} URL for media playback. */
    private String storagePath;
    private FileType fileType;
    private Long fileSize;
    private FileStatus status;
    private Instant createdAt;
}
