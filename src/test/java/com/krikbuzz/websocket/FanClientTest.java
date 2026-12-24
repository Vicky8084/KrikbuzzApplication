package com.krikbuzz.websocket;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FanClientTest {

    private final List<String> sent = new ArrayList<>();
    private final FanClient.Sink sink = new FanClient.Sink() {
        public void send(String json) { sent.add(json); }
        public void close() {}
    };

    private FanClient.Message msg(long seq) {
        return new FanClient.Message(seq, String.valueOf(seq));
    }

    @Test
    void missedBallsComeBeforeLiveOnesWithoutDuplicates() {
        FanClient fan = new FanClient(sink, Runnable::run, 2);
        fan.offer(msg(5));                              // replay ke dauran live ball
        fan.offer(msg(6));
        fan.start(List.of(msg(3), msg(4), msg(5)));     // database me 5 bhi aa chuki thi
        fan.offer(msg(7));
        assertEquals(List.of("3", "4", "5", "6", "7"), sent);
    }

    @Test
    void closedFanGetsNothing() {
        FanClient fan = new FanClient(sink, Runnable::run, 0);
        fan.start(List.of());
        fan.close();
        fan.offer(msg(1));
        assertTrue(sent.isEmpty());
    }
}
