package com.krikbuzz.websocket;

import com.krikbuzz.dto.response.BallResponse;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.ObjectMapper;

// Connected fans ki list rakhta hai aur har nayi ball sabko bhejta hai
@Component
public class LiveHub extends TextWebSocketHandler {

    private static final int SEND_TIME_LIMIT_MS = 2000;
    private static final int BUFFER_LIMIT_BYTES = 256 * 1024;

    private final Map<String, WebSocketSession> fans = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    public LiveHub(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    // naya fan juda
    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        fans.put(session.getId(),
                new ConcurrentWebSocketSessionDecorator(session, SEND_TIME_LIMIT_MS, BUFFER_LIMIT_BYTES));
    }

    // fan chala gaya
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        fans.remove(session.getId());
    }

    // SimulatorService ka publishEvent yahan pahunchta hai
    @EventListener
    public void onBall(BallResponse ball) {
        TextMessage message = new TextMessage(objectMapper.writeValueAsString(ball));
        fans.values().forEach(fan -> send(fan, message));
    }

    private void send(WebSocketSession fan, TextMessage message) {
        try {
            fan.sendMessage(message);
        } catch (Exception e) {
            fans.remove(fan.getId());
            try {
                fan.close();
            } catch (IOException ignored) {
                // connection pehle hi toot chuka hai
            }
        }
    }
}
