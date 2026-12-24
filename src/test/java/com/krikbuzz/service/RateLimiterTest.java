package com.krikbuzz.service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RateLimiterTest {

    @Test
    void fiveAllowedThenBlockedThenAllowedAgain() {
        RateLimiter limiter = new RateLimiter();
        for (int i = 0; i < 5; i++) assertTrue(limiter.allow(1L, 1000));
        assertFalse(limiter.allow(1L, 2000));
        assertTrue(limiter.allow(2L, 2000));      // doosre user par asar nahi
        assertTrue(limiter.allow(1L, 11_000));    // 10 second baad
    }
}
