package com.krikbuzz.dto.response;

import com.krikbuzz.entity.ChatMessage;
import java.time.Instant;

public record ChatResponse(String type, Long id, String matchId, String name, String text, Instant at) {

    public static ChatResponse from(ChatMessage m) {
        return new ChatResponse("chat", m.getId(), m.getMatchId(), m.getUserName(), m.getText(), m.getCreatedAt());
    }
}
