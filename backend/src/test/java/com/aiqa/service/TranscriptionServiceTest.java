package com.aiqa.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aiqa.entity.FileStatus;
import com.aiqa.entity.FileType;
import com.aiqa.entity.Transcript;
import com.aiqa.entity.TranscriptSegment;
import com.aiqa.entity.UploadedFile;
import com.aiqa.entity.User;
import com.aiqa.repository.TranscriptRepository;
import com.aiqa.repository.TranscriptSegmentRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TranscriptionServiceTest {

    @Mock
    private TranscriptRepository transcriptRepository;

    @Mock
    private TranscriptSegmentRepository transcriptSegmentRepository;

    @Test
    void transcribe_savesMockTranscriptAndThreeSegments() {
        UUID fileId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User user = User.builder()
                .id(userId)
                .email("u@example.com")
                .fullName("U")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        UploadedFile uploadedFile = UploadedFile.builder()
                .id(fileId)
                .user(user)
                .originalFilename("clip.mp3")
                .storagePath(userId + "/clip.mp3")
                .contentType("audio/mpeg")
                .sizeBytes(3L)
                .fileType(FileType.AUDIO)
                .status(FileStatus.PROCESSING)
                .createdAt(Instant.now())
                .build();

        when(transcriptRepository.findByFileId(fileId)).thenReturn(Optional.empty());
        when(transcriptRepository.save(any(Transcript.class)))
                .thenAnswer(
                        inv -> {
                            Transcript t = inv.getArgument(0);
                            if (t.getId() == null) {
                                t.setId(UUID.randomUUID());
                            }
                            return t;
                        });

        TranscriptionService svc = new TranscriptionService(transcriptRepository, transcriptSegmentRepository);

        svc.transcribe(uploadedFile);

        verify(transcriptRepository).save(any(Transcript.class));
        verify(transcriptSegmentRepository, times(3)).save(any(TranscriptSegment.class));
    }

    @Test
    void transcribe_savesCorrectMockTimestamps() {
        UUID fileId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User user = User.builder()
                .id(userId)
                .email("u@example.com")
                .fullName("U")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        UploadedFile uploadedFile = UploadedFile.builder()
                .id(fileId)
                .user(user)
                .originalFilename("a.mp3")
                .storagePath(userId + "/a.mp3")
                .contentType("audio/mpeg")
                .sizeBytes(5L)
                .fileType(FileType.AUDIO)
                .status(FileStatus.PROCESSING)
                .createdAt(Instant.now())
                .build();

        when(transcriptRepository.findByFileId(fileId)).thenReturn(Optional.empty());
        when(transcriptRepository.save(any(Transcript.class)))
                .thenAnswer(
                        inv -> {
                            Transcript t = inv.getArgument(0);
                            if (t.getId() == null) {
                                t.setId(UUID.randomUUID());
                            }
                            return t;
                        });

        TranscriptionService svc = new TranscriptionService(transcriptRepository, transcriptSegmentRepository);

        svc.transcribe(uploadedFile);

        ArgumentCaptor<TranscriptSegment> captor = ArgumentCaptor.forClass(TranscriptSegment.class);
        verify(transcriptSegmentRepository, times(3)).save(captor.capture());
        List<TranscriptSegment> saved = captor.getAllValues();
        assertThat(saved.get(0).getStartTime()).isEqualTo(0.0);
        assertThat(saved.get(0).getEndTime()).isEqualTo(5.0);
        assertThat(saved.get(1).getStartTime()).isEqualTo(5.0);
        assertThat(saved.get(1).getEndTime()).isEqualTo(10.0);
        assertThat(saved.get(2).getStartTime()).isEqualTo(10.0);
        assertThat(saved.get(2).getEndTime()).isEqualTo(15.0);
    }
}
