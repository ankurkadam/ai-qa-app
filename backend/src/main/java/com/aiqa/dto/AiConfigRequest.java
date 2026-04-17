package com.aiqa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiConfigRequest {

    @NotBlank
    @Size(max = 50)
    private String provider;

    @NotBlank
    @Size(max = 100)
    private String model;

    /** Raw API key; may be empty for Ollama. Omit or leave blank on update to keep existing key. */
    @Size(max = 500)
    private String apiKey;
}
