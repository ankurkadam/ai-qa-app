package com.aiqa.controller;

import com.aiqa.dto.ChatMessageResponse;
import com.aiqa.dto.ChatRequest;
import com.aiqa.dto.ChatSessionResponse;
import com.aiqa.dto.CreateSessionRequest;
import com.aiqa.security.AppUserDetails;
import com.aiqa.service.ChatService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public ChatSessionResponse createSession(
            @AuthenticationPrincipal AppUserDetails principal, @Valid @RequestBody CreateSessionRequest request) {
        return chatService.createSession(principal.getId(), request);
    }

    @GetMapping("/sessions")
    public List<ChatSessionResponse> listSessions(@AuthenticationPrincipal AppUserDetails principal) {
        return chatService.listSessions(principal.getId());
    }

    @PostMapping("/sessions/{id}/messages")
    public ChatMessageResponse sendMessage(
            @AuthenticationPrincipal AppUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody ChatRequest request) {
        return chatService.chat(id, principal.getId(), request.getContent());
    }

    @GetMapping("/sessions/{id}/messages")
    public List<ChatMessageResponse> getMessages(
            @AuthenticationPrincipal AppUserDetails principal, @PathVariable UUID id) {
        return chatService.getMessages(id, principal.getId());
    }
}
