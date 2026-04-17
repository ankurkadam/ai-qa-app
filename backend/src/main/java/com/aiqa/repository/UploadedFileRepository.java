package com.aiqa.repository;

import com.aiqa.entity.UploadedFile;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UploadedFileRepository extends JpaRepository<UploadedFile, UUID> {

    @Query("SELECT f FROM UploadedFile f WHERE f.user.id = :userId")
    List<UploadedFile> findByUserId(@Param("userId") UUID userId);

    @Query("SELECT f FROM UploadedFile f WHERE f.id = :id AND f.user.id = :userId")
    Optional<UploadedFile> findByIdAndUserId(@Param("id") UUID id, @Param("userId") UUID userId);
}
