package com.aiqa.controller;

import com.aiqa.dto.FileListResponse;
import com.aiqa.dto.FileUploadResponse;
import com.aiqa.dto.SummaryResponse;
import com.aiqa.dto.TranscriptResponse;
import com.aiqa.entity.UploadedFile;
import com.aiqa.security.AppUserDetails;
import com.aiqa.service.FileUploadService;
import com.aiqa.service.SummaryService;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileUploadService fileUploadService;
    private final SummaryService summaryService;

    @PostMapping("/upload")
    @ResponseStatus(HttpStatus.CREATED)
    public FileUploadResponse upload(
            @AuthenticationPrincipal AppUserDetails principal,
            @RequestParam("file") MultipartFile file) {
        UUID userId = principal.getId();
        UploadedFile saved = fileUploadService.uploadFile(file, userId);
        return FileUploadService.toResponse(saved);
    }

    @GetMapping
    public FileListResponse list(@AuthenticationPrincipal AppUserDetails principal) {
        UUID userId = principal.getId();
        List<UploadedFile> files = fileUploadService.getUserFiles(userId);
        List<FileUploadResponse> items =
                files.stream().map(FileUploadService::toResponse).collect(Collectors.toList());
        return FileListResponse.builder().files(items).build();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AppUserDetails principal, @PathVariable UUID id) {
        fileUploadService.deleteFile(id, principal.getId());
    }

    @GetMapping("/{id}/summary")
    public SummaryResponse getSummary(
            @AuthenticationPrincipal AppUserDetails principal, @PathVariable("id") UUID id) {
        return summaryService.generateSummary(id, principal.getId());
    }

    @GetMapping("/{id}/transcript")
    public TranscriptResponse getTranscript(
            @AuthenticationPrincipal AppUserDetails principal, @PathVariable("id") UUID id) {
        return summaryService.getTranscript(id, principal.getId());
    }
}
