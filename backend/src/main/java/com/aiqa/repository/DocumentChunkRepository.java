package com.aiqa.repository;

import com.aiqa.entity.DocumentChunk;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, UUID> {

    @Query("SELECT c FROM DocumentChunk c WHERE c.file.id = :fileId ORDER BY c.chunkIndex ASC")
    List<DocumentChunk> findByFileIdOrderByChunkIndex(@Param("fileId") UUID fileId);

    @Modifying
    @Query("DELETE FROM DocumentChunk c WHERE c.file.id = :fileId")
    void deleteByFileId(@Param("fileId") UUID fileId);
}
