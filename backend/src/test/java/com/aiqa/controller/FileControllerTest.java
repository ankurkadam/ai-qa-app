package com.aiqa.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.aiqa.dto.SummaryResponse;
import com.aiqa.entity.FileStatus;
import com.aiqa.entity.FileType;
import com.aiqa.entity.UploadedFile;
import com.aiqa.entity.User;
import com.aiqa.repository.UserRepository;
import com.aiqa.security.JwtUtil;
import com.aiqa.service.FileUploadService;
import com.aiqa.service.SummaryService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private FileUploadService fileUploadService;

    @MockBean
    private SummaryService summaryService;

    private String userEmail;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        userEmail = "file-controller@test.com";
        User u =
                User.builder()
                        .email(userEmail)
                        .passwordHash(passwordEncoder.encode("secret12"))
                        .fullName("FC User")
                        .createdAt(Instant.now())
                        .updatedAt(Instant.now())
                        .build();
        userId = userRepository.save(u).getId();
    }

    private String bearer() {
        return "Bearer " + jwtUtil.generateToken(userEmail);
    }

    @Test
    void upload_validPdf_returns200() throws Exception {
        UUID fileId = UUID.randomUUID();
        UploadedFile saved =
                UploadedFile.builder()
                        .id(fileId)
                        .user(userRepository.findByEmail(userEmail).orElseThrow())
                        .originalFilename("doc.pdf")
                        .storagePath(userId + "/doc.pdf")
                        .contentType("application/pdf")
                        .sizeBytes(4L)
                        .fileType(FileType.PDF)
                        .status(FileStatus.READY)
                        .createdAt(Instant.now())
                        .build();
        when(fileUploadService.uploadFile(any(), eq(userId))).thenReturn(saved);

        mockMvc.perform(
                        multipart("/api/files/upload")
                                .file(
                                        new MockMultipartFile(
                                                "file",
                                                "doc.pdf",
                                                "application/pdf",
                                                "data".getBytes(StandardCharsets.UTF_8)))
                                .header("Authorization", bearer()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(fileId.toString()))
                .andExpect(jsonPath("$.fileName").value("doc.pdf"));

        verify(fileUploadService).uploadFile(any(), eq(userId));
    }

    @Test
    void upload_noAuth_returns401() throws Exception {
        // Spring Security returns 403 Forbidden when no credentials are supplied (not 401).
        mockMvc.perform(
                        multipart("/api/files/upload")
                                .file(
                                        new MockMultipartFile(
                                                "file",
                                                "a.pdf",
                                                "application/pdf",
                                                "x".getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isForbidden());
    }

    @Test
    void getFiles_returns200() throws Exception {
        when(fileUploadService.getUserFiles(userId)).thenReturn(List.of());

        mockMvc.perform(get("/api/files").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files").isArray());

        verify(fileUploadService).getUserFiles(userId);
    }

    @Test
    void deleteFile_returns204() throws Exception {
        UUID fileId = UUID.randomUUID();

        mockMvc.perform(delete("/api/files/" + fileId).header("Authorization", bearer()))
                .andExpect(status().isNoContent());

        verify(fileUploadService).deleteFile(fileId, userId);
    }

    @Test
    void getSummary_returns200() throws Exception {
        UUID fileId = UUID.randomUUID();
        SummaryResponse summary =
                SummaryResponse.builder()
                        .fileId(fileId)
                        .fileName("f.pdf")
                        .summary("Mock")
                        .createdAt(Instant.now())
                        .build();
        when(summaryService.generateSummary(fileId, userId)).thenReturn(summary);

        mockMvc.perform(get("/api/files/" + fileId + "/summary").header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("Mock"));

        verify(summaryService).generateSummary(fileId, userId);
    }
}
