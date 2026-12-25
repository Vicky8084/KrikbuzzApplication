package com.krikbuzz.service;

import com.krikbuzz.client.LlmClient;
import com.krikbuzz.dto.response.BallResponse;
import com.krikbuzz.dto.response.CommentaryResponse;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.util.CommentaryRules;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

@Service
public class CommentaryService {

    private static final Logger log = LoggerFactory.getLogger(CommentaryService.class);
    private static final int BATCH = 6;

    private static final String PROMPT = """
            You are a lively cricket commentator. You get one delivery per input line.
            For EVERY line reply with exactly one line: seq|commentary
            Use only the facts in that line. Never say how a batter got out, where the ball went
            in the field, or any statistic. For a WICKET line always include the word OUT.
            Maximum 15 words. No other text.""";

    private final LlmClient llmClient;
    private final BallRepository ballRepository;
    private final AudienceTracker audience;
    private final ApplicationEventPublisher events;
    private final String model;
    private final long intervalMs;

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final Deque<BallResponse> waiting = new ArrayDeque<>();
    private long lastCallAt;

    public CommentaryService(LlmClient llmClient, BallRepository ballRepository, AudienceTracker audience,
                             ApplicationEventPublisher events,
                             @Value("${app.llm.commentary-model}") String model,
                             @Value("${app.commentary.interval-ms}") long intervalMs) {
        this.llmClient = llmClient;
        this.ballRepository = ballRepository;
        this.audience = audience;
        this.events = events;
        this.model = model;
        this.intervalMs = intervalMs;
    }

    // simulator ke thread par chalta hai, isliye yahan sirf queue: AI ka wait nahi
    @EventListener
    public synchronized void onBall(BallResponse ball) {
        if (!audience.hasViewers()) {
            waiting.clear();
            return;
        }
        waiting.addLast(ball);
        if (waiting.size() > BATCH) waiting.pollFirst();
        long now = System.currentTimeMillis();
        if (waiting.size() == BATCH && now - lastCallAt >= intervalMs) {
            List<BallResponse> batch = new ArrayList<>(waiting);
            waiting.clear();
            lastCallAt = now;
            executor.execute(() -> comment(batch));     // ek call me poora batch
        }
    }

    private void comment(List<BallResponse> batch) {
        try {
            String input = batch.stream().map(this::describe).collect(Collectors.joining("\n"));
            String reply = llmClient.complete(model, PROMPT, input, 700).orElse("");
            Map<Long, BallResponse> bySeq =
                    batch.stream().collect(Collectors.toMap(BallResponse::seq, Function.identity()));
            for (String line : reply.split("\n")) {
                publish(line.trim(), bySeq);
            }
        } catch (Exception e) {
            log.warn("Commentary failed: {}", e.toString());   // template line pehle se hai
        }
    }

    private void publish(String line, Map<Long, BallResponse> bySeq) {
        String[] parts = line.split("\\|", 2);
        if (parts.length != 2 || !parts[0].trim().matches("\\d{1,18}")) return;
        BallResponse ball = bySeq.get(Long.parseLong(parts[0].trim()));
        if (ball == null) return;
        String text = parts[1].trim();
        Set<Integer> known = Set.copyOf(List.of(ball.innings(), ball.over(), ball.ball(), ball.runs(),
                ball.extras(), ball.totalRuns(), ball.totalWickets(), ball.target()));
        if (!CommentaryRules.isSafe(text, ball.batter(), ball.runs(), ball.extraType(), ball.wicket(), known)) return;
        ballRepository.saveCommentary(ball.matchId(), ball.seq(), text);
        events.publishEvent(new CommentaryResponse("commentary", ball.seq(), ball.matchId(), text));
    }

    private String describe(BallResponse b) {
        String result = b.wicket() ? "WICKET"
                : !b.extraType().equals("NONE") ? b.extraType()
                : b.runs() + " runs";
        return b.seq() + "|over " + b.over() + "." + b.ball() + "|bowler=" + b.bowler() + "|batter=" + b.batter()
                + "|" + result + "|score " + b.totalRuns() + "/" + b.totalWickets();
    }
}
