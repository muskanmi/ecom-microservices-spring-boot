package com.ecommerce.supportai.history;

import jakarta.persistence.*;

import java.time.Instant;

/** One message of a customer's support conversation. */
@Entity
@Table(name = "support_chat_log", indexes = @Index(columnList = "userId, id"))
public class ChatLogEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ChatRole role;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String text;

    @Column(nullable = false)
    private Instant createdAt;

    protected ChatLogEntry() {
    }

    public ChatLogEntry(Long userId, ChatRole role, String text, Instant createdAt) {
        this.userId = userId;
        this.role = role;
        this.text = text;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public ChatRole getRole() {
        return role;
    }

    public String getText() {
        return text;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
