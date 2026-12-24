package com.krikbuzz.service;

import com.krikbuzz.dto.response.ChatResponse;
import com.krikbuzz.entity.ChatMessage;
import com.krikbuzz.repository.ChatMessageRepository;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ChatService {

    private final ChatMessageRepository chatRepository;
    private final RateLimiter rateLimiter;
    private final ModerationService moderationService;
    private final MatchService matchService;
    private final ApplicationEventPublisher events;

    public ChatService(ChatMessageRepository chatRepository, RateLimiter rateLimiter,
                       ModerationService moderationService, MatchService matchService,
                       ApplicationEventPublisher events) {
        this.chatRepository = chatRepository;
        this.rateLimiter = rateLimiter;
        this.moderationService = moderationService;
        this.matchService = matchService;
        this.events = events;
    }

    public ChatResponse send(String matchId, Long userId, String userName, String text) {
        matchService.checkMatch(matchId);
        if (!rateLimiter.allow(userId, System.currentTimeMillis())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Max 5 messages per 10 seconds");
        }
        if (moderationService.isAbusive(text)) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "Message blocked by moderation");
        }
        ChatMessage saved = chatRepository.save(new ChatMessage(userId, userName, matchId, text.trim()));
        ChatResponse response = ChatResponse.from(saved);
        events.publishEvent(response);      // LiveHub sabko bhejega
        return response;
    }

    // pichle 50 messages, purana pehle
    public List<ChatResponse> recent(String matchId) {
        matchService.checkMatch(matchId);
        return chatRepository.findTop50ByMatchIdOrderByIdDesc(matchId)
                .reversed().stream().map(ChatResponse::from).toList();
    }
}
