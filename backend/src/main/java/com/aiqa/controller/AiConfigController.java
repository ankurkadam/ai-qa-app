package com.aiqa.controller;

import com.aiqa.dto.AiConfigRequest;
import com.aiqa.dto.AiConfigResponse;
import com.aiqa.dto.AiTestConnectionResponse;
import com.aiqa.security.AppUserDetails;
import com.aiqa.service.AiConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai-config")
@RequiredArgsConstructor
public class AiConfigController {

    private final AiConfigService aiConfigService;

    @PostMapping
    public AiConfigResponse save(
            @AuthenticationPrincipal AppUserDetails principal, @Valid @RequestBody AiConfigRequest request) {
        return aiConfigService.saveConfig(principal.getId(), request);
    }

    @GetMapping
    public ResponseEntity<AiConfigResponse> get(@AuthenticationPrincipal AppUserDetails principal) {
        return aiConfigService
                .findConfig(principal.getId())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/test")
    public AiTestConnectionResponse test(@AuthenticationPrincipal AppUserDetails principal) {
        return aiConfigService.testConnection(principal.getId());
    }
}
