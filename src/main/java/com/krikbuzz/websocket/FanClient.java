package com.krikbuzz.websocket;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.Executor;

// Ek connected fan. Rule: ek fan ko ek time par sirf EK thread bhejta hai,
// isliye order nahi bigadta aur slow fan baaki fans ko nahi rokta.
public class FanClient {

    private static final int MAX_PENDING = 1000;

    public record Message(long seq, String json) {}

    // asli network bhejne wala hissa (test me nakli de sakte hain)
    public interface Sink {
        void send(String json) throws Exception;
        void close();
    }

    private final Sink sink;
    private final Executor executor;
    private final Queue<Message> pending = new ArrayDeque<>();
    private boolean busy = true;     // shuru me replay hona hai, live balls queue me rukengi
    private boolean closed = false;
    private long lastSent;

    public FanClient(Sink sink, Executor executor, long since) {
        this.sink = sink;
        this.executor = executor;
        this.lastSent = since;
    }

    // pehle missed balls, phir queue wali live balls
    public void start(List<Message> missed) {
        for (Message m : missed) deliver(m);
        drain();
    }

    // nayi live ball: sirf queue me daalo, network ka wait mat karo
    public synchronized void offer(Message message) {
        if (closed) return;
        if (pending.size() >= MAX_PENDING) {   // bahut slow fan: band karo, wo ?since= se wapas aayega
            close();
            return;
        }
        pending.add(message);
        if (!busy) {
            busy = true;
            executor.execute(this::drain);
        }
    }

    public synchronized void close() {
        if (closed) return;
        closed = true;
        pending.clear();
        executor.execute(sink::close);
    }

    private void drain() {
        while (true) {
            Message next;
            synchronized (this) {
                next = pending.poll();
                if (next == null || closed) {
                    busy = false;
                    return;
                }
            }
            deliver(next);
        }
    }

    private void deliver(Message m) {
        boolean isBall = m.seq() > 0;      // chat ka seq 0 hota hai
        if (isClosed() || (isBall && m.seq() <= lastSent)) return;   // duplicate ball mat bhejo
        try {
            sink.send(m.json());
            if (isBall) lastSent = m.seq();
        } catch (Exception e) {
            close();
        }
    }

    private synchronized boolean isClosed() {
        return closed;
    }
}
