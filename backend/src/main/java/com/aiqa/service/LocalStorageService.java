package com.aiqa.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class LocalStorageService {

    private final Path uploadRoot;

    public LocalStorageService(@Value("${yamlapp.upload-dir}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    /**
     * Persists the file under {@code {upload-dir}/{userId}/{uuid}-{originalName}} and returns the path
     * relative to the upload root: {@code {userId}/{uuid}-{originalName}}.
     */
    public String store(MultipartFile file, UUID userId) {
        String original = safeOriginalFilename(file.getOriginalFilename());
        String relative = userId + "/" + UUID.randomUUID() + "-" + original;
        Path target = uploadRoot.resolve(relative).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new IllegalArgumentException("Invalid storage path");
        }
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to store file", e);
        }
        return relative;
    }

    public void delete(String filePath) {
        Path target = uploadRoot.resolve(filePath).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new IllegalArgumentException("Invalid storage path");
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to delete file", e);
        }
    }

    /** Resolves a storage path returned by {@link #store} to an absolute path under the upload root. */
    public Path resolveAbsolutePath(String relativeStoragePath) {
        Path target = uploadRoot.resolve(relativeStoragePath).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new IllegalArgumentException("Invalid storage path");
        }
        return target;
    }

    private static String safeOriginalFilename(String name) {
        if (name == null || name.isBlank()) {
            return "file";
        }
        String base = Paths.get(name).getFileName().toString();
        return base.isBlank() ? "file" : base;
    }
}
