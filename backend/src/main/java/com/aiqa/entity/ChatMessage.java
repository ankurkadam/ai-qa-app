package com.aiqa.entity;

import com.aiqa.util.JsonbTypeHandler;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Type;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "chat_messages")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private ChatSession session;

    @Column(name = "chat_role", nullable = false, length = 32)
    private String role;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** JSON array of timestamp citations (see {@link com.aiqa.dto.TimestampDto}); stored as JSONB in PostgreSQL. */
    @Column(name = "msg_timestamps", columnDefinition = "jsonb")
    @Type(JsonbTypeHandler.class)
    private String timestamps;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public UUID getSessionId() {
        return session != null ? session.getId() : null;
    }
}
