package com.krikbuzz.service;

import com.krikbuzz.dto.response.BallResponse;
import com.krikbuzz.entity.Prediction;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.PredictionRepository;
import com.krikbuzz.util.PredictionRules;
import java.util.List;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

// har ball ka event sunta hai; over khatam hone par points deta hai
@Service
public class ScoringService {

    private final BallRepository ballRepository;
    private final PredictionRepository predictionRepository;

    public ScoringService(BallRepository ballRepository, PredictionRepository predictionRepository) {
        this.ballRepository = ballRepository;
        this.predictionRepository = predictionRepository;
    }

    @EventListener
    public void onBall(BallResponse ball) {
        boolean sixthBall = "NONE".equals(ball.extraType()) && ball.overs().endsWith(".0");
        boolean allOut = ball.totalWickets() >= 10;
        boolean chased = ball.target() > 0 && ball.totalRuns() >= ball.target();
        if (!sixthBall && !allOut && !chased) return;

        List<Prediction> pending = predictionRepository.findByMatchIdAndGameNoAndInningsAndOverNoAndPointsIsNull(
                ball.matchId(), ball.game(), ball.innings(), ball.over());
        if (pending.isEmpty()) return;

        int runsInOver = ballRepository
                .findByMatchIdAndGameNoAndInningsOrderBySeqAsc(ball.matchId(), ball.game(), ball.innings())
                .stream()
                .filter(b -> b.getOverNo() == ball.over())
                .mapToInt(b -> b.getRuns() + b.getExtras())
                .sum();

        pending.forEach(p -> p.setPoints(PredictionRules.points(p.getBucket(), runsInOver)));
        predictionRepository.saveAll(pending);
    }
}
