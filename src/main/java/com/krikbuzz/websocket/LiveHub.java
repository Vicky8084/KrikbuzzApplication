package com.krikbuzz.websocket;

import com.krikbuzz.dto.response.BallResponse;
import com.krikbuzz.dto.response.ChatResponse;
import com.krikbuzz.dto.response.CommentaryResponse;
import com.krikbuzz.service.AudienceTracker;
import com.krikbuzz.service.MatchService;
import com.krikbuzz.service.SimulatorService;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;

@Component
public class LiveHub extends TextWebSocketHandler {

    private final Map<String, FanClient> fans = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final MatchService matchService;
    private final ObjectMapper objectMapper;

    private final AudienceTracker audience;

    public LiveHub(MatchService matchService, ObjectMapper objectMapper, AudienceTracker audience) {
        this.audience = audience;
        this.matchService = matchService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws IOException {
        // URL: /ws?matchId=demo&since=42
        MultiValueMap<String, String> query =
                UriComponentsBuilder.fromUri(session.getUri()).build().getQueryParams();
        String matchId = query.getFirst("matchId");
        long since;
        try {
            String text = query.getFirst("since");
            since = text == null ? -1 : Long.parseLong(text);   // -1 = sirf live chahiye
        } catch (NumberFormatException e) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }
        if (!SimulatorService.MATCH_ID.equals(matchId)) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        FanClient fan = new FanClient(sink(session), executor, Math.max(since, 0));
        // PEHLE register, PHIR database: isse beech wali koi ball miss nahi hoti
        fans.put(session.getId(), fan);
        audience.join();
        executor.execute(() -> {
            try {
                List<FanClient.Message> missed = since < 0 ? List.of()
                        : matchService.ballsSince(matchId, since).stream().map(this::toMessage).toList();
                fan.start(missed);
            } catch (Exception e) {
                fan.close();
            }
        });
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        FanClient fan = fans.remove(session.getId());
        if (fan != null) {
            audience.leave();
            fan.close();
        }
    }

    @EventListener
    public void onBall(BallResponse ball) {
        FanClient.Message message = toMessage(ball);   // JSON ek hi baar banta hai
        fans.values().forEach(fan -> fan.offer(message));
    }

    @EventListener
    public void onChat(ChatResponse chat) {
        FanClient.Message message = new FanClient.Message(0, objectMapper.writeValueAsString(chat));
        fans.values().forEach(fan -> fan.offer(message));
    }

    @EventListener
    public void onCommentary(CommentaryResponse commentary) {
        // ball wala "seq" nahi, "ballSeq" hai, isliye replay par asar nahi
        FanClient.Message message = new FanClient.Message(0, objectMapper.writeValueAsString(commentary));
        fans.values().forEach(fan -> fan.offer(message));
    }

    private FanClient.Message toMessage(BallResponse ball) {
        return new FanClient.Message(ball.seq(), objectMapper.writeValueAsString(ball));
    }

    private FanClient.Sink sink(WebSocketSession session) {
        return new FanClient.Sink() {
            @Override
            public void send(String json) throws Exception {
                session.sendMessage(new TextMessage(json));
            }

            @Override
            public void close() {
                try {
                    session.close();
                } catch (IOException ignored) {
                    // connection pehle hi toot chuka hai
                }
            }
        };
    }
}
