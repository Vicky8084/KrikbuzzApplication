package com.krikbuzz.controller;

import com.krikbuzz.dto.request.ChatRequest;
import com.krikbuzz.dto.response.ChatResponse;
import com.krikbuzz.service.ChatService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{id}/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ChatResponse send(@PathVariable("id") String id,
                             @AuthenticationPrincipal Jwt jwt,
                             @Valid @RequestBody ChatRequest request) {
        return chatService.send(id, Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("name"), request.text());
    }

    @GetMapping
    public Map<String, List<ChatResponse>> recent(@PathVariable("id") String id) {
        return Map.of("messages", chatService.recent(id));
    }
}
