package com.aiqa.service;

import com.aiqa.entity.Transcript;
import com.aiqa.entity.TranscriptSegment;
import com.aiqa.entity.UploadedFile;
import com.aiqa.repository.TranscriptRepository;
import com.aiqa.repository.TranscriptSegmentRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class TranscriptionService {

    private final TranscriptRepository transcriptRepository;
    private final TranscriptSegmentRepository transcriptSegmentRepository;

    @Transactional
    public void transcribe(UploadedFile file) {
        log.warn("Using mock transcription — Whisper requires OpenAI API key");

        transcriptRepository.findByFileId(file.getId()).ifPresent(transcriptRepository::delete);

        // Mock transcript — replace with Whisper when OpenAI is configured
        String mockText =
                "This is a mock transcript for local testing. "
                        + "The audio contains a discussion about artificial intelligence "
                        + "and machine learning concepts.";

        Instant now = Instant.now();
        Transcript transcript =
                Transcript.builder()
                        .uploadedFile(file)
                        .fullText(mockText)
                        .language("en")
                        .title(file.getOriginalFilename())
                        .createdAt(now)
                        .build();
        transcript = transcriptRepository.save(transcript);

        transcriptSegmentRepository.save(
                TranscriptSegment.builder()
                        .transcript(transcript)
                        .segmentIndex(0)
                        .startTime(0.0)
                        .endTime(5.0)
                        .text("This is a mock transcript for local testing.")
                        .createdAt(now)
                        .build());
        transcriptSegmentRepository.save(
                TranscriptSegment.builder()
                        .transcript(transcript)
                        .segmentIndex(1)
                        .startTime(5.0)
                        .endTime(10.0)
                        .text("The audio contains a discussion about artificial intelligence.")
                        .createdAt(now)
                        .build());
        transcriptSegmentRepository.save(
                TranscriptSegment.builder()
                        .transcript(transcript)
                        .segmentIndex(2)
                        .startTime(10.0)
                        .endTime(15.0)
                        .text("and machine learning concepts.")
                        .createdAt(now)
                        .build());
    }
}
