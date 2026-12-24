package com.krikbuzz.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private String userName;
    private String matchId;

    @Column(length = 300)
    private String text;

    private Instant createdAt;

    protected ChatMessage() {}

    public ChatMessage(Long userId, String userName, String matchId, String text) {
        this.userId = userId;
        this.userName = userName;
        this.matchId = matchId;
        this.text = text;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getUserName() { return userName; }
    public String getMatchId() { return matchId; }
    public String getText() { return text; }
    public Instant getCreatedAt() { return createdAt; }
}
