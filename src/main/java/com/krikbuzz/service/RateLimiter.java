package com.krikbuzz.service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

// sliding window: har user ke pichle messages ka time yaad rakho
@Component
public class RateLimiter {

    private static final int MAX_MESSAGES = 5;
    private static final long WINDOW_MS = 10_000;

    private final Map<Long, Deque<Long>> history = new HashMap<>();

    public synchronized boolean allow(Long userId, long now) {
        Deque<Long> times = history.computeIfAbsent(userId, id -> new ArrayDeque<>());
        while (!times.isEmpty() && now - times.peekFirst() >= WINDOW_MS) {
            times.pollFirst();      // 10 second se purane hatao
        }
        if (times.size() >= MAX_MESSAGES) return false;
        times.addLast(now);
        return true;
    }
}
