package com.aiqa.service;

import com.aiqa.dto.SummaryResponse;
import com.aiqa.dto.TranscriptResponse;
import com.aiqa.dto.TranscriptSegmentDto;
import com.aiqa.entity.AiConfig;
import com.aiqa.entity.DocumentChunk;
import com.aiqa.entity.FileType;
import com.aiqa.entity.Transcript;
import com.aiqa.entity.TranscriptSegment;
import com.aiqa.entity.UploadedFile;
import com.aiqa.repository.DocumentChunkRepository;
import com.aiqa.repository.TranscriptRepository;
import com.aiqa.repository.TranscriptSegmentRepository;
import com.aiqa.repository.UploadedFileRepository;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class SummaryService {

    private static final int MAX_CHUNKS = 10;

    private static final String PROMPT_PREFIX = "Summarize the following content in 3-5 concise bullet points:\n\n";

    private static final String SUMMARY_SYSTEM =
            "You are a precise assistant. Output only bullet points, no preamble.";

    private final UploadedFileRepository uploadedFileRepository;
    private final DocumentChunkRepository documentChunkRepository;
    private final TranscriptRepository transcriptRepository;
    private final TranscriptSegmentRepository transcriptSegmentRepository;
    private final AiConfigService aiConfigService;
    private final AiProviderService aiProviderService;

    @Transactional(readOnly = true)
    public SummaryResponse generateSummary(UUID fileId, UUID userId) {
        UploadedFile file =
                uploadedFileRepository
                        .findByIdAndUserId(fileId, userId)
                        .orElseThrow(() -> new NoSuchElementException("File not found"));

        String context = buildContext(file);
        log.debug("Summary context length={}", context.length());

        AiConfig aiConfig = aiConfigService.getConfigForAiCall(userId);
        String userPrompt = PROMPT_PREFIX + context;
        String summaryText = aiProviderService.generateResponse(aiConfig, SUMMARY_SYSTEM, userPrompt);

        Instant createdAt = Instant.now();
        return SummaryResponse.builder()
                .fileId(file.getId())
                .fileName(file.getOriginalFilename())
                .summary(summaryText)
                .createdAt(createdAt)
                .build();
    }

    @Transactional(readOnly = true)
    public TranscriptResponse getTranscript(UUID fileId, UUID userId) {
        uploadedFileRepository
                .findByIdAndUserId(fileId, userId)
                .orElseThrow(() -> new NoSuchElementException("File not found"));
        Transcript transcript =
                transcriptRepository
                        .findByFileId(fileId)
                        .orElseThrow(() -> new NoSuchElementException("Transcript not found"));
        List<TranscriptSegment> segments = transcriptSegmentRepository.findByTranscriptFileId(fileId);
        List<TranscriptSegmentDto> segmentDtos =
                segments.stream()
                        .map(
                                s ->
                                        TranscriptSegmentDto.builder()
                                                .id(s.getId())
                                                .startTime(s.getStartTime())
                                                .endTime(s.getEndTime())
                                                .text(s.getText())
                                                .build())
                        .collect(Collectors.toList());
        return TranscriptResponse.builder()
                .fileId(fileId)
                .fullText(transcript.getFullText() != null ? transcript.getFullText() : "")
                .segments(segmentDtos)
                .build();
    }

    private String buildContext(UploadedFile file) {
        FileType type = file.getFileType();
        if (type == FileType.PDF) {
            List<DocumentChunk> chunks = documentChunkRepository.findByFileIdOrderByChunkIndex(file.getId());
            return chunks.stream()
                    .limit(MAX_CHUNKS)
                    .map(DocumentChunk::getContent)
                    .collect(Collectors.joining("\n\n"));
        }
        if (type == FileType.AUDIO || type == FileType.VIDEO) {
            return transcriptRepository
                    .findByFileId(file.getId())
                    .map(Transcript::getFullText)
                    .map(t -> t != null ? t : "")
                    .orElse("");
        }
        return "";
    }
}
