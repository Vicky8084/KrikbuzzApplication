package com.krikbuzz.service;

import com.krikbuzz.dto.response.BallResponse;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.ExtraType;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.util.CricketRules;
import com.krikbuzz.util.Teams;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@EnableScheduling
public class SimulatorService {

    public static final String MATCH_ID = "demo";

    private final BallRepository ballRepository;
    private final ApplicationEventPublisher events;

    private final AudienceTracker audience;

    public SimulatorService(BallRepository ballRepository, ApplicationEventPublisher events,
                            AudienceTracker audience) {
        this.audience = audience;
        this.ballRepository = ballRepository;
        this.events = events;
    }

    // pichli ball khatam hone ke 2 second baad agli (fan ko predict karne ka time mile)
    @Scheduled(fixedDelay = 2000)
    public void tick() {
        // koi na dekh raha ho to database ko sone do (free plan ke compute hours bachte hain)
        if (audience.matchInUse()) nextBall();
    }

    // jab tak action chal raha hai, nayi ball nahi banegi (same lock)
    public synchronized <T> T whileNoBall(Supplier<T> action) {
        return action.get();
    }

    // synchronized: scheduler aur admin ek saath aayein to bhi same seq na bane
    public synchronized BallResponse nextBall() {
        Ball last = ballRepository.findTopByMatchIdOrderBySeqDesc(MATCH_ID).orElse(null);

        // Step 1: kaunsa game, kaunsi innings
        int game = 1, innings = 1, target = 0;
        if (last != null) {
            game = last.getGameNo();
            innings = last.getInnings();
            target = last.getTarget();
            if (CricketRules.isInningsOver(last.getTotalRuns(), last.getTotalWickets(),
                    last.getLegalBalls(), last.getTarget())) {
                if (innings == 1) {
                    innings = 2;
                    target = last.getTotalRuns() + 1;
                } else {
                    game++;
                    innings = 1;
                    target = 0;
                    // pichle 30 game rakho (kai ghante), warna free database bhar jayega
                    ballRepository.deleteOldGames(MATCH_ID, game - 30);
                }
            }
        }

        // Step 2: abhi ki state
        List<Ball> played = ballRepository.findByMatchIdAndGameNoAndInningsOrderBySeqAsc(MATCH_ID, game, innings);
        CricketRules.State state = CricketRules.replay(played);

        // Step 3: nayi ball banao
        Ball ball = new Ball();
        ball.setMatchId(MATCH_ID);
        ball.setSeq(last == null ? 1 : last.getSeq() + 1);
        ball.setGameNo(game);
        ball.setInnings(innings);
        ball.setTarget(target);
        ball.setOverNo(state.legalBalls() / 6 + 1);
        ball.setBallNo(state.legalBalls() % 6 + 1);
        ball.setBatter(Teams.batters(innings).get(state.striker()));
        ball.setBowler(Teams.bowlers(innings).get(6 + (ball.getOverNo() - 1) % 5));
        addRandomResult(ball);
        ball.setTotalRuns(state.runs() + ball.getRuns() + ball.getExtras());
        ball.setTotalWickets(state.wickets() + (ball.isWicket() ? 1 : 0));
        ball.setLegalBalls(state.legalBalls() + (ball.isLegal() ? 1 : 0));

        // Step 4: pehle save, phir sabko batao
        BallResponse response = BallResponse.from(ballRepository.save(ball));
        events.publishEvent(response);
        return response;
    }

    // 0-99 me se random number: kis range me aaya, wahi result
    private void addRandomResult(Ball ball) {
        int r = ThreadLocalRandom.current().nextInt(100);
        if (r < 4) { ball.setExtraType(ExtraType.WIDE); ball.setExtras(1); }
        else if (r < 6) { ball.setExtraType(ExtraType.NO_BALL); ball.setExtras(1); }
        else if (r < 11) { ball.setWicket(true); }
        else if (r < 40) { ball.setRuns(0); }
        else if (r < 68) { ball.setRuns(1); }
        else if (r < 77) { ball.setRuns(2); }
        else if (r < 79) { ball.setRuns(3); }
        else if (r < 93) { ball.setRuns(4); }
        else { ball.setRuns(6); }
    }
}
