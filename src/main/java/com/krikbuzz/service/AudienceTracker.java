package com.krikbuzz.service;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

// koi dekh raha hai ya nahi. Khali stadium me AI call karna free limit ki barbadi hai.
@Component
public class AudienceTracker {

    private static final long RECENT_MS = 60_000;

    private final AtomicInteger sockets = new AtomicInteger();
    private volatile long lastRead;

    public void join() { sockets.incrementAndGet(); }
    public void leave() { sockets.decrementAndGet(); }
    public void touch() { lastRead = System.currentTimeMillis(); }

    public boolean hasViewers() {
        return sockets.get() > 0 || System.currentTimeMillis() - lastRead < RECENT_MS;
    }
}
