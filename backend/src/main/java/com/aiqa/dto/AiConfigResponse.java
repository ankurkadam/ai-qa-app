package com.aiqa.dto;

import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiConfigResponse {

    private UUID id;
    private String provider;
    private String model;
    private String apiKeyMasked;
    private Instant updatedAt;
}
