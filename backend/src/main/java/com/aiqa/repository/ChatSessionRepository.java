package com.aiqa.repository;

import com.aiqa.entity.ChatSession;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChatSessionRepository extends JpaRepository<ChatSession, UUID> {

    List<ChatSession> findByUser_IdOrderByCreatedAtDesc(UUID userId);

    @Query("SELECT s FROM ChatSession s WHERE s.id = :id AND s.user.id = :userId")
    Optional<ChatSession> findByIdAndUserId(@Param("id") UUID id, @Param("userId") UUID userId);
}
