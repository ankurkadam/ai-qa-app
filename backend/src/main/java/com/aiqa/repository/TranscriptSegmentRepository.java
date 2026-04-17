package com.aiqa.repository;

import com.aiqa.entity.TranscriptSegment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TranscriptSegmentRepository extends JpaRepository<TranscriptSegment, UUID> {

    @Query("SELECT s FROM TranscriptSegment s WHERE s.transcript.id = :transcriptId ORDER BY s.segmentIndex ASC")
    List<TranscriptSegment> findByTranscriptId(@Param("transcriptId") UUID transcriptId);

    @Query(
            "SELECT s FROM TranscriptSegment s WHERE s.transcript.uploadedFile.id = :fileId ORDER BY s.segmentIndex ASC")
    List<TranscriptSegment> findByTranscriptFileId(@Param("fileId") UUID fileId);
}
