package com.krikbuzz.config;

import com.krikbuzz.websocket.LiveHub;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final LiveHub liveHub;

    public WebSocketConfig(LiveHub liveHub) {
        this.liveHub = liveHub;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(liveHub, "/ws").setAllowedOriginPatterns("*");
    }
}
