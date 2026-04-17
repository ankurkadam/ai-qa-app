package com.aiqa.repository;

import com.aiqa.entity.AiConfig;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiConfigRepository extends JpaRepository<AiConfig, UUID> {

    Optional<AiConfig> findByUser_Id(UUID userId);
}
