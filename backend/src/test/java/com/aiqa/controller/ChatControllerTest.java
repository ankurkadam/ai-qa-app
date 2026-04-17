package com.aiqa.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.aiqa.dto.ChatMessageResponse;
import com.aiqa.dto.ChatSessionResponse;
import com.aiqa.dto.CreateSessionRequest;
import com.aiqa.entity.User;
import com.aiqa.repository.UserRepository;
import com.aiqa.security.JwtUtil;
import com.aiqa.service.ChatService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private ChatService chatService;

    private String userEmail;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        userEmail = "chat-controller@test.com";
        User u =
                User.builder()
                        .email(userEmail)
                        .passwordHash(passwordEncoder.encode("secret12"))
                        .fullName("Chat User")
                        .createdAt(Instant.now())
                        .updatedAt(Instant.now())
                        .build();
        userId = userRepository.save(u).getId();
    }

    private String bearer() {
        return "Bearer " + jwtUtil.generateToken(userEmail);
    }

    @Test
    void createSession_returns200() throws Exception {
        UUID sessionId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        ChatSessionResponse resp =
                ChatSessionResponse.builder()
                        .id(sessionId)
                        .fileId(fileId)
                        .title("t")
                        .createdAt(Instant.now())
                        .build();
        when(chatService.createSession(eq(userId), any(CreateSessionRequest.class))).thenReturn(resp);

        mockMvc.perform(
                        post("/api/chat/sessions")
                                .header("Authorization", bearer())
                                .contentType(APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                Map.of("fileId", fileId, "title", "My session"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(sessionId.toString()));

        verify(chatService).createSession(eq(userId), any(CreateSessionRequest.class));
    }

    @Test
    void sendMessage_returns200() throws Exception {
        UUID sessionId = UUID.randomUUID();
        ChatMessageResponse reply =
                ChatMessageResponse.builder()
                        .id(UUID.randomUUID())
                        .role("ASSISTANT")
                        .content("answer")
                        .timestamps(List.of())
                        .createdAt(Instant.now())
                        .build();
        when(chatService.chat(eq(sessionId), eq(userId), eq("hello"))).thenReturn(reply);

        mockMvc.perform(
                        post("/api/chat/sessions/" + sessionId + "/messages")
                                .header("Authorization", bearer())
                                .contentType(APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of("content", "hello"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("answer"));

        verify(chatService).chat(sessionId, userId, "hello");
    }

    @Test
    void getMessages_returns200() throws Exception {
        UUID sessionId = UUID.randomUUID();
        List<ChatMessageResponse> list =
                List.of(
                        ChatMessageResponse.builder()
                                .id(UUID.randomUUID())
                                .role("USER")
                                .content("hi")
                                .timestamps(List.of())
                                .createdAt(Instant.now())
                                .build());
        when(chatService.getMessages(sessionId, userId)).thenReturn(list);

        mockMvc.perform(get("/api/chat/sessions/" + sessionId + "/messages").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("hi"));

        verify(chatService).getMessages(sessionId, userId);
    }
}
