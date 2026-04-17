package com.aiqa.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aiqa.dto.AuthResponse;
import com.aiqa.dto.LoginRequest;
import com.aiqa.dto.RegisterRequest;
import com.aiqa.entity.User;
import com.aiqa.repository.UserRepository;
import com.aiqa.security.JwtUtil;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String JWT_SECRET = "test-secret-must-be-at-least-32-bytes-long";
    private static final long JWT_EXPIRY_MS = 86_400_000L;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private JwtUtil jwtUtil;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(JWT_SECRET, JWT_EXPIRY_MS);
        authService = new AuthService(userRepository, passwordEncoder, jwtUtil);
    }

    @Test
    void register_success() {
        RegisterRequest request = RegisterRequest.builder()
                .name("Alice")
                .email("alice@example.com")
                .password("password12")
                .build();
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password12")).thenReturn("encoded-hash");

        AuthResponse response = authService.register(request);

        String expectedToken = jwtUtil.generateToken("alice@example.com");
        assertThat(response.getToken()).isEqualTo(expectedToken);
        assertThat(response.getEmail()).isEqualTo("alice@example.com");
        assertThat(response.getName()).isEqualTo("Alice");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getEmail()).isEqualTo("alice@example.com");
        assertThat(saved.getPasswordHash()).isEqualTo("encoded-hash");
        assertThat(saved.getFullName()).isEqualTo("Alice");
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void register_duplicateEmail() {
        RegisterRequest request = RegisterRequest.builder()
                .name("Bob")
                .email("bob@example.com")
                .password("password12")
                .build();
        User existing = User.builder()
                .id(UUID.randomUUID())
                .email("bob@example.com")
                .passwordHash("x")
                .fullName("Bob")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        when(userRepository.findByEmail("bob@example.com")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Email already registered");

        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void login_success() {
        LoginRequest request =
                LoginRequest.builder().email("carol@example.com").password("password12").build();
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("carol@example.com")
                .passwordHash("stored-hash")
                .fullName("Carol")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        when(userRepository.findByEmail("carol@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password12", "stored-hash")).thenReturn(true);

        AuthResponse response = authService.login(request);

        assertThat(response.getToken()).isEqualTo(jwtUtil.generateToken("carol@example.com"));
        assertThat(response.getEmail()).isEqualTo("carol@example.com");
        assertThat(response.getName()).isEqualTo("Carol");
    }

    @Test
    void login_wrongPassword() {
        LoginRequest request =
                LoginRequest.builder().email("dave@example.com").password("wrong").build();
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("dave@example.com")
                .passwordHash("stored-hash")
                .fullName("Dave")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        when(userRepository.findByEmail("dave@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "stored-hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request)).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void login_userNotFound() {
        LoginRequest request =
                LoginRequest.builder().email("nobody@example.com").password("password12").build();
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request)).isInstanceOf(BadCredentialsException.class);
    }
}
