package com.krikbuzz.service;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

// koi dekh raha hai ya nahi. Khali stadium me AI call karna free limit ki barbadi hai.
@Component
public class AudienceTracker {

    private static final long RECENT_MS = 60_000;
    private static final long IDLE_MS = 600_000;    // 10 minute tak koi na aaye to simulator rukta hai

    private final AtomicInteger sockets = new AtomicInteger();
    private volatile long lastRead = System.currentTimeMillis();

    public void join() { sockets.incrementAndGet(); }
    public void leave() { sockets.decrementAndGet(); }
    public void touch() { lastRead = System.currentTimeMillis(); }

    // simulator ke liye: koi juda hai ya pichle 10 minute me match dekha gaya
    public boolean matchInUse() {
        return sockets.get() > 0 || System.currentTimeMillis() - lastRead < IDLE_MS;
    }

    public boolean hasViewers() {
        return sockets.get() > 0 || System.currentTimeMillis() - lastRead < RECENT_MS;
    }
}
