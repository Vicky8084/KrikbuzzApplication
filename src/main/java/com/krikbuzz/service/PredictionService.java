package com.krikbuzz.service;

import com.krikbuzz.dto.request.PredictionRequest;
import com.krikbuzz.dto.response.LeaderboardRow;
import com.krikbuzz.dto.response.OpenOver;
import com.krikbuzz.dto.response.PredictionResponse;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Prediction;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.PredictionRepository;
import com.krikbuzz.util.CricketRules;
import com.krikbuzz.util.PredictionRules;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PredictionService {

    private final PredictionRepository predictionRepository;
    private final BallRepository ballRepository;
    private final SimulatorService simulatorService;
    private final MatchService matchService;

    public PredictionService(PredictionRepository predictionRepository, BallRepository ballRepository,
                             SimulatorService simulatorService, MatchService matchService) {
        this.predictionRepository = predictionRepository;
        this.ballRepository = ballRepository;
        this.simulatorService = simulatorService;
        this.matchService = matchService;
    }

    // agla over, jo abhi shuru nahi hua
    public OpenOver openOver(String matchId) {
        matchService.checkMatch(matchId);
        Ball last = ballRepository.findTopByMatchIdOrderBySeqDesc(matchId).orElse(null);
        if (last == null) return new OpenOver(1, 1, 1);

        boolean inningsOver = CricketRules.isInningsOver(last.getTotalRuns(), last.getTotalWickets(),
                last.getLegalBalls(), last.getTarget());
        if (!inningsOver && last.getOverNo() < 20) {
            return new OpenOver(last.getGameNo(), last.getInnings(), last.getOverNo() + 1);
        }
        if (last.getInnings() == 1) return new OpenOver(last.getGameNo(), 2, 1);
        return new OpenOver(last.getGameNo() + 1, 1, 1);
    }

    public PredictionResponse predict(String matchId, Long userId, String userName, PredictionRequest request) {
        if (!PredictionRules.BUCKETS.contains(request.bucket())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "bucket must be 0-5, 6-10 or 11+");
        }
        // check aur save ke beech koi nayi ball nahi ban sakti
        return simulatorService.whileNoBall(() -> {
            OpenOver open = openOver(matchId);
            if (request.innings() != open.innings() || request.over() != open.over()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This over is locked or not open yet");
            }
            if (predictionRepository.existsByUserIdAndMatchIdAndGameNoAndInningsAndOverNo(
                    userId, matchId, open.game(), open.innings(), open.over())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Already predicted for this over");
            }
            predictionRepository.save(new Prediction(userId, userName, matchId,
                    open.game(), open.innings(), open.over(), request.bucket()));
            return new PredictionResponse(open.innings(), open.over(), request.bucket());
        });
    }

    public List<LeaderboardRow> leaderboard(String matchId) {
        matchService.checkMatch(matchId);
        return predictionRepository.leaderboard(matchId);
    }
}
