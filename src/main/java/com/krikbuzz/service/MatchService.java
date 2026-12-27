package com.krikbuzz.service;

import com.krikbuzz.dto.response.BallResponse;
import com.krikbuzz.dto.response.ScoreboardResponse;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.util.CricketRules;
import com.krikbuzz.util.Teams;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MatchService {

    private final BallRepository ballRepository;

    private final AudienceTracker audience;

    public MatchService(BallRepository ballRepository, AudienceTracker audience) {
        this.ballRepository = ballRepository;
        this.audience = audience;
    }

    public List<BallResponse> ballsSince(String matchId, long since) {
        checkMatch(matchId);
        return ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, since)
                .stream().map(BallResponse::from).toList();
    }

    public ScoreboardResponse scoreboard(String matchId) {
        checkMatch(matchId);
        Ball last = ballRepository.findTopByMatchIdOrderBySeqDesc(matchId).orElse(null);

        // abhi tak ek bhi ball nahi
        if (last == null) {
            return new ScoreboardResponse(matchId, Teams.TEAM_A, Teams.TEAM_B, "UPCOMING", 1, 1,
                    Teams.TEAM_A, 0, 0, "0.0", 0, 0, null, null, 0);
        }

        // striker pata karne ke liye is innings ki balls replay karo
        CricketRules.State state = CricketRules.replay(ballRepository
                .findByMatchIdAndGameNoAndInningsOrderBySeqAsc(matchId, last.getGameNo(), last.getInnings()));
        boolean over = CricketRules.isInningsOver(last.getTotalRuns(), last.getTotalWickets(),
                last.getLegalBalls(), last.getTarget());
        List<String> batters = Teams.batters(last.getInnings());

        return new ScoreboardResponse(matchId, Teams.TEAM_A, Teams.TEAM_B,
                over ? "INNINGS_BREAK" : "LIVE",
                last.getGameNo(), last.getInnings(),
                last.getInnings() == 1 ? Teams.TEAM_A : Teams.TEAM_B,
                last.getTotalRuns(), last.getTotalWickets(),
                CricketRules.overs(last.getLegalBalls()),
                CricketRules.runRate(last.getTotalRuns(), last.getLegalBalls()),
                last.getTarget(),
                over ? null : batters.get(state.striker()),
                over ? null : batters.get(state.nonStriker()),
                last.getSeq());
    }

    public void checkMatch(String matchId) {
        if (!SimulatorService.MATCH_ID.equals(matchId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found");
        }
        audience.touch();      // har match request ka matlab: koi use kar raha hai
    }
}
