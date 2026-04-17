package com.aiqa.repository;

import com.aiqa.entity.Transcript;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TranscriptRepository extends JpaRepository<Transcript, UUID> {

    @Query("SELECT t FROM Transcript t WHERE t.uploadedFile.id = :fileId")
    Optional<Transcript> findByFileId(@Param("fileId") UUID fileId);
}
